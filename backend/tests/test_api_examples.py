"""Keeps docs/api true: every example there is compared with what the API really answers.

After a deliberate API change, rewrite the files with UPDATE_EXAMPLES=1 and review the diff.
"""

import json
import os
import re
from pathlib import Path

import psycopg
import pytest

from app.database import get_connection
from app.main import app
from tests.test_auth import google_claims

EXAMPLES = Path(__file__).parents[2] / "docs" / "api"
UPDATE = os.environ.get("UPDATE_EXAMPLES") == "1"

CAR = "00000000-0000-4000-9000-000000000007"
MISSING_CAR = "00000000-0000-4000-9000-999999999999"
BUYER = {"email": "buyer@example.com", "password": "correct horse"}

# These differ on every run, so the examples hold fixed values instead.
FIXED_VALUES = {
    "accessToken": "example-access-token",
    "refreshToken": "example-refresh-token",
    "createdAt": "2026-12-26T12:00:00.123456Z",
    "changedAt": "2026-12-26T12:00:00.123456Z",
    "checkedAt": "2026-12-26T12:00:00.123456Z",
}
EXAMPLE_ID = "00000000-0000-4000-a000-000000000001"
SEEDED_ID = re.compile("00000000-0000-4000-[89]000-")


def with_fixed_values(value):
    if isinstance(value, list):
        return [with_fixed_values(item) for item in value]
    if not isinstance(value, dict):
        return value
    result = {key: FIXED_VALUES.get(key) or with_fixed_values(item) for key, item in value.items()}
    if "id" in result and not SEEDED_ID.match(result["id"]):
        result["id"] = EXAMPLE_ID
    return result


@pytest.fixture
def check(client):
    seen = set()

    def _check(name, method, path, status, *, body=None, headers=None, documented_path=None):
        response = client.request(method, f"/api/v1{path}", json=body, headers=headers)
        assert response.status_code == status, response.text
        answer = response.json() if response.content else None
        example = {
            "request": {
                "method": method,
                "path": f"/api/v1{documented_path or path}",
                "auth": headers is not None,
                "body": with_fixed_values(body),
            },
            "response": {"status": status, "body": with_fixed_values(answer)},
        }
        file = EXAMPLES / f"{name}.json"
        if UPDATE:
            file.parent.mkdir(parents=True, exist_ok=True)
            file.write_text(json.dumps(example, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        assert json.loads(file.read_text(encoding="utf-8")) == example
        seen.add(file)
        return answer

    yield _check
    # An example that no test checks could go stale unnoticed.
    folders = {file.parent for file in seen}
    assert {file for folder in folders for file in folder.glob("*.json")} == seen


def test_auth_examples(check):
    account = BUYER | {"displayName": "Buyer"}
    tokens = check("auth/register", "POST", "/auth/register", 201, body=account)
    check("auth/register-email-taken", "POST", "/auth/register", 409, body=account)
    invalid = {"email": "not-an-email", "password": "short", "displayName": ""}
    check("auth/register-invalid", "POST", "/auth/register", 422, body=invalid)

    check("auth/login", "POST", "/auth/login", 200, body=BUYER)
    wrong = BUYER | {"password": "wrong password"}
    check("auth/login-wrong-password", "POST", "/auth/login", 401, body=wrong)
    # The example above was the first failure; the limit is five.
    for _ in range(4):
        check("auth/login-wrong-password", "POST", "/auth/login", 401, body=wrong)
    check("auth/login-too-many-attempts", "POST", "/auth/login", 429, body=wrong)

    check("auth/refresh", "POST", "/auth/refresh", 200, body={"refreshToken": tokens["refreshToken"]})
    check("auth/refresh-invalid", "POST", "/auth/refresh", 401, body={"refreshToken": "unknown"})

    google_token = {"idToken": "example-google-id-token"}
    with google_claims():
        check("auth/google-email-taken", "POST", "/auth/google", 409, body=google_token)
    with google_claims(sub="google-2", email="other@example.com"):
        check("auth/google", "POST", "/auth/google", 200, body=google_token)


def test_car_examples(check):
    check("cars/list", "GET", "/cars?make=BMW&sort=priceAsc", 200)
    check("cars/list-empty", "GET", "/cars?make=Nobody", 200)
    check("cars/list-invalid", "GET", "/cars?priceMin=-1&sort=random", 422)
    check("cars/count", "GET", "/cars/count?bodyType=suv&bodyType=sedan&fuel=petrol&arOnly=true", 200)
    check("cars/price-histogram", "GET", "/cars/price-histogram?bodyType=suv", 200)
    check("cars/price-histogram-empty", "GET", "/cars/price-histogram?make=Nobody", 200)
    check("cars/locations", "GET", "/cars/locations", 200)
    check("cars/detail", "GET", f"/cars/{CAR}", 200)
    # Estates have no 3D model, so modelUrl is null.
    check("cars/detail-without-ar", "GET", "/cars/00000000-0000-4000-9000-000000000005", 200)
    check("cars/detail-not-found", "GET", f"/cars/{MISSING_CAR}", 404)


def test_favourite_examples(check, auth):
    check("favourites/add", "PUT", f"/me/favourites/{CAR}", 204, headers=auth)
    check("favourites/list", "GET", "/me/favourites", 200, headers=auth)
    check("favourites/remove", "DELETE", f"/me/favourites/{CAR}", 204, headers=auth)
    check("favourites/list-without-token", "GET", "/me/favourites", 401)


def test_price_alert_examples(check, auth, client, db):
    filters = {"make": "BMW", "bodyType": ["sedan"], "priceMax": 30000}
    alert = check("price-alerts/create", "POST", "/me/price-alerts", 201, body=filters, headers=auth)

    changes = "/me/price-alerts/changes?since="
    documented = changes + FIXED_VALUES["checkedAt"]
    since = client.get(f"/api/v1{changes}2020-01-01T00:00:00Z", headers=auth).json()["checkedAt"]
    check("price-alerts/changes-empty", "GET", changes + since, 200, headers=auth, documented_path=documented)
    try:
        db.execute("UPDATE cars SET price = 26900 WHERE id = %s", (CAR,))
        check("price-alerts/changes", "GET", changes + since, 200, headers=auth, documented_path=documented)
    finally:
        db.execute("UPDATE cars SET price = 27900 WHERE id = %s", (CAR,))

    path = "/me/price-alerts/"
    check("price-alerts/delete", "DELETE", path + alert["id"], 204, headers=auth, documented_path=path + EXAMPLE_ID)


def test_viewing_request_examples(check, auth):
    request = {"carId": CAR, "preferredTime": "2099-01-15T10:00:00Z", "message": "Can I see it on Thursday?"}
    check("viewing-requests/create", "POST", "/viewing-requests", 201, body=request, headers=auth)
    past = request | {"preferredTime": "2020-01-15T10:00:00Z"}
    check("viewing-requests/create-in-the-past", "POST", "/viewing-requests", 422, body=past, headers=auth)
    missing = request | {"carId": MISSING_CAR}
    check("viewing-requests/create-car-not-found", "POST", "/viewing-requests", 404, body=missing, headers=auth)


def test_health_examples(check):
    check("health/ok", "GET", "/health", 200)

    def broken_connection():
        raise psycopg.OperationalError

    app.dependency_overrides[get_connection] = broken_connection
    try:
        check("health/database-unavailable", "GET", "/health", 503)
    finally:
        app.dependency_overrides.clear()
