import secrets
from typing import Annotated
from uuid import UUID, uuid4

from fastapi import APIRouter, Depends, HTTPException, Request

from app.database import Db
from app.repositories import users
from app.schemas import GoogleRequest, LoginRequest, RefreshRequest, RegisterRequest, Tokens
from app.security import (
    ACCESS_TOKEN_LIFETIME,
    create_access_token,
    hash_refresh_token,
    hasher,
    unauthorized,
    verify_google_token,
    verify_password,
)

router = APIRouter(prefix="/auth", tags=["auth"])


def issue_tokens(request: Request, db: Db, user_id: UUID, family_id: UUID | None = None) -> Tokens:
    refresh_token = secrets.token_urlsafe(32)
    users.add_refresh_token(db, user_id, family_id or uuid4(), hash_refresh_token(refresh_token))
    return Tokens(
        access_token=create_access_token(user_id, request.app.state.settings.jwt_secret),
        refresh_token=refresh_token,
        expires_in=int(ACCESS_TOKEN_LIFETIME.total_seconds()),
    )


@router.post("/register", status_code=201)
def register(body: RegisterRequest, request: Request, db: Db) -> Tokens:
    user_id = users.create(db, body.email, body.display_name, password_hash=hasher.hash(body.password))
    if user_id is None:
        raise HTTPException(409, "An account with this email already exists")
    return issue_tokens(request, db, user_id)


@router.post("/login")
def login(body: LoginRequest, request: Request, db: Db) -> Tokens:
    limiter = request.app.state.login_limiter
    key = (request.client.host, body.email)
    limiter.start_attempt(key)
    user = users.find_by_email(db, body.email)
    if not verify_password(body.password, user and user["password_hash"]):
        raise unauthorized("Wrong email or password")
    limiter.reset(key)
    return issue_tokens(request, db, user["id"])


def google_claims(body: GoogleRequest, request: Request) -> dict:
    return verify_google_token(body.id_token, request.app.state.settings.google_client_id)


# Claims come before Db so that no pooled connection is held while Google responds.
@router.post("/google")
def google(claims: Annotated[dict, Depends(google_claims)], request: Request, db: Db) -> Tokens:
    google_sub = claims["sub"]
    email = claims["email"].lower()
    user_id = (
        users.find_id_by_google_sub(db, google_sub)
        or users.create(db, email, claims.get("name") or email, google_sub=google_sub)
        # A simultaneous request may have just created the account.
        or users.find_id_by_google_sub(db, google_sub)
    )
    if user_id is None:
        raise HTTPException(409, "This email already has a password account")
    return issue_tokens(request, db, user_id)


@router.post("/refresh")
def refresh(body: RefreshRequest, request: Request, db: Db) -> Tokens:
    token_hash = hash_refresh_token(body.refresh_token)
    session = users.use_refresh_token(db, token_hash)
    if session is None:
        users.revoke_family_of_reused_token(db, token_hash)
        # The exception below would roll the revocation back.
        db.commit()
        raise unauthorized("Invalid or expired refresh token")
    return issue_tokens(request, db, session["user_id"], session["family_id"])
