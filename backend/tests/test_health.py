import psycopg

from app.database import get_connection
from app.main import app


def test_health_ok(client):
    response = client.get("/api/v1/health")

    assert response.status_code == 200
    assert response.json() == {"status": "ok"}


def test_health_unavailable_when_database_is_down(client):
    def broken_connection():
        raise psycopg.OperationalError

    app.dependency_overrides[get_connection] = broken_connection
    try:
        response = client.get("/api/v1/health")
    finally:
        app.dependency_overrides.clear()

    assert response.status_code == 503
    assert response.json() == {"detail": "Database unavailable"}
