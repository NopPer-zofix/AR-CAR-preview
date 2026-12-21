import hashlib
import math
import secrets
import time
from collections import defaultdict
from datetime import UTC, datetime, timedelta
from functools import partial
from threading import Lock
from typing import Annotated
from uuid import UUID

import jwt
from argon2 import PasswordHasher
from argon2.exceptions import VerifyMismatchError
from fastapi import Depends, HTTPException, Request
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from google.auth.exceptions import GoogleAuthError, TransportError
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token

ACCESS_TOKEN_LIFETIME = timedelta(minutes=15)
ALGORITHM = "HS256"

hasher = PasswordHasher()
# Verified for unknown accounts so that response time does not reveal which emails exist.
UNKNOWN_USER_HASH = hasher.hash(secrets.token_hex())
bearer = HTTPBearer(auto_error=False)


def verify_password(password: str, stored_hash: str | None) -> bool:
    try:
        hasher.verify(stored_hash or UNKNOWN_USER_HASH, password)
    except VerifyMismatchError:
        return False
    return stored_hash is not None


def create_access_token(user_id: UUID, secret: str) -> str:
    claims = {"sub": str(user_id), "exp": datetime.now(UTC) + ACCESS_TOKEN_LIFETIME}
    return jwt.encode(claims, secret, algorithm=ALGORITHM)


def hash_refresh_token(token: str) -> bytes:
    return hashlib.sha256(token.encode()).digest()


def unauthorized(detail: str) -> HTTPException:
    return HTTPException(401, detail, headers={"WWW-Authenticate": "Bearer"})


def get_current_user_id(
    request: Request,
    credentials: Annotated[HTTPAuthorizationCredentials | None, Depends(bearer)],
) -> UUID:
    if credentials is None:
        raise unauthorized("Missing access token")
    try:
        claims = jwt.decode(
            credentials.credentials,
            request.app.state.settings.jwt_secret,
            algorithms=[ALGORITHM],
            options={"require": ["sub", "exp"]},
        )
        return UUID(claims["sub"])
    except (jwt.InvalidTokenError, ValueError) as error:
        raise unauthorized("Invalid or expired access token") from error


CurrentUserId = Annotated[UUID, Depends(get_current_user_id)]


def verify_google_token(token: str, client_id: str | None) -> dict:
    if client_id is None:
        raise HTTPException(503, "Google sign-in is not configured")
    try:
        transport = partial(google_requests.Request(), timeout=5)
        claims = id_token.verify_oauth2_token(token, transport, client_id, clock_skew_in_seconds=10)
    except TransportError as error:
        raise HTTPException(503, "Google sign-in is unavailable") from error
    except (ValueError, GoogleAuthError) as error:
        raise unauthorized("Invalid Google token") from error
    if not claims.get("email_verified"):
        raise unauthorized("Google email is not verified")
    return claims


class LoginLimiter:
    MAX_ATTEMPTS = 5
    WINDOW_SECONDS = 15 * 60

    def __init__(self) -> None:
        self._attempts: dict[tuple[str, str], list[float]] = defaultdict(list)
        self._lock = Lock()

    def start_attempt(self, key: tuple[str, str]) -> None:
        with self._lock:
            self._drop_expired()
            attempts = self._attempts[key]
            if len(attempts) >= self.MAX_ATTEMPTS:
                retry_after = math.ceil(attempts[0] + self.WINDOW_SECONDS - time.monotonic())
                raise HTTPException(429, "Too many failed logins", headers={"Retry-After": str(max(retry_after, 1))})
            attempts.append(time.monotonic())

    def reset(self, key: tuple[str, str]) -> None:
        with self._lock:
            self._attempts.pop(key, None)

    def clear(self) -> None:
        with self._lock:
            self._attempts.clear()

    def _drop_expired(self) -> None:
        oldest = time.monotonic() - self.WINDOW_SECONDS
        for key, attempts in list(self._attempts.items()):
            recent = [attempt for attempt in attempts if attempt > oldest]
            if recent:
                self._attempts[key] = recent
            else:
                del self._attempts[key]
