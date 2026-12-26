from concurrent.futures import ThreadPoolExecutor
from datetime import UTC, datetime, timedelta
from unittest.mock import DEFAULT, patch

import jwt
import pytest

from app.main import app
from app.repositories import users

LOGIN = "/api/v1/auth/login"
REFRESH = "/api/v1/auth/refresh"
GOOGLE = "/api/v1/auth/google"
FAVOURITES = "/api/v1/me/favourites"
CREDENTIALS = {"email": "buyer@example.com", "password": "correct horse"}


def test_register_then_login_with_different_email_case(client, register):
    assert register().status_code == 201

    response = client.post(LOGIN, json={**CREDENTIALS, "email": "Buyer@Example.com"})

    assert response.status_code == 200
    headers = {"Authorization": f"Bearer {response.json()['accessToken']}"}
    assert client.get(FAVOURITES, headers=headers).status_code == 200


def test_password_is_stored_as_argon2id(register, db):
    register()
    stored = db.execute("SELECT password_hash FROM users").fetchone()[0]
    assert stored.startswith("$argon2id$")


def test_register_rejects_duplicate_and_invalid_input(client, register):
    register()
    assert register("BUYER@example.com").status_code == 409
    body = {"email": "not-an-email", "password": "hunter2", "displayName": ""}
    response = client.post("/api/v1/auth/register", json=body)
    assert response.status_code == 422
    assert [error["field"] for error in response.json()["errors"]] == ["email", "password", "displayName"]
    assert "hunter2" not in response.text


def test_login_failures_look_the_same_and_are_rate_limited(client, register):
    register()
    wrong = {**CREDENTIALS, "password": "wrong password"}
    unknown = {**wrong, "email": "nobody@example.com"}
    first = client.post(LOGIN, json=wrong)
    assert first.status_code == 401
    assert client.post(LOGIN, json=unknown).json() == first.json()

    for _ in range(4):
        assert client.post(LOGIN, json=wrong).status_code == 401

    blocked = client.post(LOGIN, json=CREDENTIALS)
    assert blocked.status_code == 429
    assert int(blocked.headers["Retry-After"]) > 0


def refresh(client, token):
    return client.post(REFRESH, json={"refreshToken": token})


def test_refresh_can_be_retried_after_a_lost_response(client, register):
    first = register().json()["refreshToken"]
    assert refresh(client, first).status_code == 200
    assert refresh(client, first).status_code == 200


def test_late_reuse_revokes_only_that_session(client, register, db):
    first = register().json()["refreshToken"]
    other_device = client.post(LOGIN, json=CREDENTIALS).json()["refreshToken"]
    second = refresh(client, first).json()["refreshToken"]
    db.execute("UPDATE refresh_tokens SET used_at = used_at - interval '1 minute'")

    assert refresh(client, first).status_code == 401
    assert refresh(client, second).status_code == 401
    assert refresh(client, other_device).status_code == 200


def test_parallel_logins_cannot_exceed_the_limit(client, register):
    register()
    with ThreadPoolExecutor(10) as pool:
        wrong = {**CREDENTIALS, "password": "wrong password"}
        statuses = list(pool.map(lambda _: client.post(LOGIN, json=wrong).status_code, range(10)))
    assert statuses.count(401) == 5


def test_expired_refresh_token_is_rejected(client, register, db):
    token = register().json()["refreshToken"]
    db.execute("UPDATE refresh_tokens SET expires_at = now() - interval '1 second'")
    assert client.post(REFRESH, json={"refreshToken": token}).status_code == 401


def signed(secret="test-secret-test-secret-test-secret", minutes=5, subject="00000000-0000-4000-8000-000000000001"):
    claims = {"sub": subject, "exp": datetime.now(UTC) + timedelta(minutes=minutes)}
    return jwt.encode(claims, secret, algorithm="HS256")


@pytest.mark.parametrize(
    "token",
    [signed(minutes=-1), signed(secret="another-secret-another-secret-123"), signed(subject="not-a-uuid"), "garbage"],
)
def test_bad_access_token_is_rejected(client, token):
    response = client.get(FAVOURITES, headers={"Authorization": f"Bearer {token}"})
    assert response.status_code == 401


def test_token_for_missing_user_cannot_write(client):
    response = client.post("/api/v1/me/price-alerts", json={}, headers={"Authorization": f"Bearer {signed()}"})
    assert response.status_code == 401


def google_claims(**overrides):
    claims = {"sub": "google-1", "email": "Buyer@example.com", "email_verified": True, "name": "Buyer"}
    return patch("app.security.id_token.verify_oauth2_token", return_value=claims | overrides)


def test_google_sign_in_creates_one_account(client, db):
    with google_claims():
        assert client.post(GOOGLE, json={"idToken": "x"}).status_code == 200
        assert client.post(GOOGLE, json={"idToken": "x"}).status_code == 200
    assert db.execute("SELECT count(*) FROM users").fetchone()[0] == 1


def test_google_sign_in_does_not_wait_with_a_database_connection(client):
    def verify(*_, **__):
        assert app.state.pool.get_stats().get("pool_available") == app.state.pool.get_stats()["pool_size"]
        return {"sub": "google-1", "email": "buyer@example.com", "email_verified": True}

    with patch("app.security.id_token.verify_oauth2_token", side_effect=verify):
        assert client.post(GOOGLE, json={"idToken": "x"}).status_code == 200


def test_simultaneous_first_google_sign_in(client):
    with google_claims():
        client.post(GOOGLE, json={"idToken": "x"})
        find = users.find_id_by_google_sub
        with patch.object(users, "find_id_by_google_sub", side_effect=[None, DEFAULT], wraps=find):
            assert client.post(GOOGLE, json={"idToken": "x"}).status_code == 200


def test_google_sign_in_does_not_take_over_password_account(client, register):
    register()
    with google_claims():
        assert client.post(GOOGLE, json={"idToken": "x"}).status_code == 409


def test_google_sign_in_rejects_bad_tokens(client):
    assert client.post(GOOGLE, json={"idToken": "garbage"}).status_code == 401
    with google_claims(email_verified=False):
        assert client.post(GOOGLE, json={"idToken": "x"}).status_code == 401


def test_password_login_is_refused_for_google_only_account(client):
    with google_claims():
        client.post(GOOGLE, json={"idToken": "x"})
    assert client.post(LOGIN, json=CREDENTIALS).status_code == 401
