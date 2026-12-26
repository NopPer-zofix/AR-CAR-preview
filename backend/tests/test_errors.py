import logging

import pytest
from fastapi.testclient import TestClient

from app.database import get_connection
from app.main import app

CARS = "/api/v1/cars"
LOGIN = "/api/v1/auth/login"


@pytest.mark.parametrize(
    ("method", "path", "status"),
    [
        ("GET", "/nowhere", 404),
        ("GET", "/api/v1/models/missing.glb", 404),
        ("GET", f"{CARS}/00000000-0000-4000-9000-999999999999", 404),
        ("POST", CARS, 405),
        ("GET", "/api/v1/me/favourites", 401),
    ],
)
def test_errors_share_one_shape(client, method, path, status):
    response = client.request(method, path)

    assert response.status_code == status
    assert list(response.json()) == ["detail"]
    assert isinstance(response.json()["detail"], str)


def test_validation_error_names_the_fields_without_echoing_input(client):
    response = client.post(LOGIN, json={"email": "not-an-email", "password": "s3cret" * 50})

    assert response.status_code == 422
    assert response.json()["detail"] == "Invalid request"
    assert [error["field"] for error in response.json()["errors"]] == ["email", "password"]
    assert "s3cret" not in response.text


def test_validation_error_about_the_whole_request_has_no_field(client):
    prices = client.get(CARS, params={"priceMin": 2, "priceMax": 1}).json()["errors"]
    assert prices == [{"field": None, "message": "priceMin must not exceed priceMax"}]

    broken_json = client.post(LOGIN, content="{", headers={"Content-Type": "application/json"}).json()["errors"]
    assert [error["field"] for error in broken_json] == [None]


def test_unexpected_error_hides_its_cause(client, caplog):
    def broken_connection():
        raise RuntimeError("secret cause")

    app.dependency_overrides[get_connection] = broken_connection
    try:
        with caplog.at_level(logging.INFO, "uvicorn.error"):
            response = TestClient(app, raise_server_exceptions=False).get(CARS)
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 500
    assert response.json() == {"detail": "Internal server error"}
    assert "GET /api/v1/cars 500" in caplog.text


def test_requests_are_logged_without_query_or_line_breaks(client, caplog):
    with caplog.at_level(logging.INFO, "uvicorn.error"):
        client.get(CARS, params={"location": "Nicosia"})
        client.get("/a%0Afake")
        client.get("/api/v1/health")

    messages = [record.getMessage() for record in caplog.records if record.name == "uvicorn.error"]
    assert len(messages) == 2
    assert messages[0].startswith("GET /api/v1/cars 200 ")
    assert messages[1].startswith("GET /a%0Afake 404 ")
