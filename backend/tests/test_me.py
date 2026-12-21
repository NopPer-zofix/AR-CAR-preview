from datetime import UTC, datetime, timedelta

import psycopg
import pytest

CAR = "00000000-0000-4000-9000-000000000007"
MISSING_CAR = "00000000-0000-4000-9000-999999999999"
FAVOURITES = "/api/v1/me/favourites"
ALERTS = "/api/v1/me/price-alerts"
VIEWINGS = "/api/v1/viewing-requests"


@pytest.mark.parametrize(
    ("method", "path"),
    [
        ("GET", FAVOURITES),
        ("PUT", f"{FAVOURITES}/{CAR}"),
        ("DELETE", f"{FAVOURITES}/{CAR}"),
        ("POST", ALERTS),
        ("DELETE", f"{ALERTS}/{CAR}"),
        ("GET", f"{ALERTS}/changes"),
        ("POST", VIEWINGS),
    ],
)
def test_routes_need_a_token(client, method, path):
    assert client.request(method, path).status_code == 401


def test_favourites(client, auth):
    for _ in range(2):
        assert client.put(f"{FAVOURITES}/{CAR}", headers=auth).status_code == 204
    assert [car["id"] for car in client.get(FAVOURITES, headers=auth).json()] == [CAR]

    assert client.delete(f"{FAVOURITES}/{CAR}", headers=auth).status_code == 204
    assert client.get(FAVOURITES, headers=auth).json() == []
    assert client.put(f"{FAVOURITES}/{MISSING_CAR}", headers=auth).status_code == 404


def test_price_drop_reaches_only_matching_alerts(client, auth, db):
    client.post(ALERTS, json={"make": "BMW", "bodyType": ["sedan"]}, headers=auth)
    client.post(ALERTS, json={"fuel": ["petrol"]}, headers=auth)
    since = client.get(f"{ALERTS}/changes", params={"since": "2020-01-01T00:00:00Z"}, headers=auth).json()["checkedAt"]
    diesel = "00000000-0000-4000-9000-000000000005"
    try:
        db.execute("UPDATE cars SET price = price - 1000 WHERE id = ANY(%s::uuid[])", ([CAR, diesel],))
        changes = client.get(f"{ALERTS}/changes", params={"since": since}, headers=auth).json()
        db.execute("UPDATE cars SET price = price + 1000 WHERE id = ANY(%s::uuid[])", ([CAR, diesel],))
        rise = client.get(f"{ALERTS}/changes", params={"since": changes["checkedAt"]}, headers=auth).json()
    finally:
        db.execute("UPDATE cars SET price = 27900 WHERE id = %s", (CAR,))
        db.execute("UPDATE cars SET price = 14200 WHERE id = %s", (diesel,))

    assert [(c["carId"], c["oldPrice"], c["newPrice"]) for c in changes["changes"]] == [(CAR, 27900, 26900)]
    assert rise["changes"] == []


def changes_since(client, auth, since):
    return client.get(f"{ALERTS}/changes", params={"since": since}, headers=auth).json()


def test_reversed_price_drop_is_not_reported(client, auth, db):
    client.post(ALERTS, json={"make": "BMW"}, headers=auth)
    since = changes_since(client, auth, "2020-01-01T00:00:00Z")["checkedAt"]
    db.execute("UPDATE cars SET price = 25900 WHERE id = %s", (CAR,))
    db.execute("UPDATE cars SET price = 27900 WHERE id = %s", (CAR,))
    assert changes_since(client, auth, since)["changes"] == []


def test_price_drop_committed_during_a_check_is_reported_once(client, auth, db, database_url):
    client.post(ALERTS, json={"make": "BMW"}, headers=auth)
    since = changes_since(client, auth, "2020-01-01T00:00:00Z")["checkedAt"]
    try:
        with psycopg.connect(database_url) as slow_update:
            slow_update.execute("UPDATE cars SET price = 26900 WHERE id = %s", (CAR,))
            during = changes_since(client, auth, since)
        after = changes_since(client, auth, during["checkedAt"])
        later = changes_since(client, auth, after["checkedAt"])
    finally:
        db.execute("UPDATE cars SET price = 27900 WHERE id = %s", (CAR,))
    assert [len(result["changes"]) for result in (during, after, later)] == [0, 1, 0]


def test_number_of_alerts_is_limited(client, auth):
    statuses = [client.post(ALERTS, json={"make": "BMW"}, headers=auth).status_code for _ in range(21)]
    assert statuses == [201] * 20 + [409]


def test_alert_belongs_to_its_owner(client, auth, register):
    alert = client.post(ALERTS, json={"make": "BMW"}, headers=auth)
    assert alert.status_code == 201
    path = f"{ALERTS}/{alert.json()['id']}"
    other = {"Authorization": f"Bearer {register('other@example.com').json()['accessToken']}"}

    assert client.delete(path, headers=other).status_code == 404
    assert client.delete(path, headers=auth).status_code == 204


def test_changes_without_alerts_are_empty(client, auth):
    response = client.get(f"{ALERTS}/changes", params={"since": "2020-01-01T00:00:00Z"}, headers=auth)
    assert response.json()["changes"] == []


def test_viewing_request(client, auth, db):
    tomorrow = (datetime.now(UTC) + timedelta(days=1)).isoformat()
    body = {"carId": CAR, "preferredTime": tomorrow, "message": "Can I see it?"}

    response = client.post(VIEWINGS, json=body, headers=auth)

    assert response.status_code == 201
    assert response.json()["status"] == "new"
    assert db.execute("SELECT message FROM viewing_requests").fetchone()[0] == "Can I see it?"


def test_viewing_request_validation(client, auth):
    body = {"carId": CAR, "message": "Hello"}
    assert (
        client.post(VIEWINGS, json={**body, "preferredTime": "2020-01-01T10:00:00Z"}, headers=auth).status_code == 422
    )
    assert client.post(VIEWINGS, json={**body, "message": "  "}, headers=auth).status_code == 422
    assert client.post(VIEWINGS, json={**body, "carId": MISSING_CAR}, headers=auth).status_code == 404
