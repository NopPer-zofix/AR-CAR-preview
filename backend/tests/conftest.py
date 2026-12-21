from pathlib import Path

import psycopg
import pytest
from fastapi.testclient import TestClient
from testcontainers.community.postgres import PostgresContainer

from app.main import app

MIGRATIONS = Path(__file__).parents[1] / "migrations"


@pytest.fixture(scope="session")
def database_url():
    with PostgresContainer("postgres:18", driver=None) as container:
        url = container.get_connection_url()
        migrations = sorted(MIGRATIONS.glob("V*.sql"), key=lambda path: int(path.name[1:].split("__")[0]))
        with psycopg.connect(url) as connection:
            for migration in migrations:
                connection.execute(migration.read_text(encoding="utf-8"))
        yield url


@pytest.fixture(scope="session")
def shared_client(database_url):
    parameters = psycopg.conninfo.conninfo_to_dict(database_url)
    environment = {
        "PGHOST": parameters["host"],
        "PGPORT": str(parameters["port"]),
        "PGDATABASE": parameters["dbname"],
        "PGUSER": parameters["user"],
        "PGPASSWORD": parameters["password"],
        "JWT_SECRET": "test-secret-test-secret-test-secret",
        "GOOGLE_CLIENT_ID": "test-client-id",
    }
    with pytest.MonkeyPatch.context() as monkeypatch:
        for name, value in environment.items():
            monkeypatch.setenv(name, value)
        with TestClient(app) as client:
            yield client


@pytest.fixture
def db(database_url):
    with psycopg.connect(database_url, autocommit=True) as connection:
        yield connection


@pytest.fixture
def client(shared_client, db):
    db.execute("TRUNCATE users CASCADE")
    app.state.login_limiter.clear()
    return shared_client


@pytest.fixture
def register(client):
    def _register(email="buyer@example.com"):
        body = {"email": email, "password": "correct horse", "displayName": "Buyer"}
        return client.post("/api/v1/auth/register", json=body)

    return _register


@pytest.fixture
def auth(register):
    return {"Authorization": f"Bearer {register().json()['accessToken']}"}
