from uuid import UUID

from fastapi import APIRouter, HTTPException
from psycopg.types.json import Jsonb
from pydantic import AwareDatetime

from app.database import Db
from app.repositories import cars
from app.schemas import (
    CarSummary,
    PriceAlert,
    PriceChanges,
    SearchCriteria,
    ViewingRequest,
    ViewingRequestCreate,
)
from app.security import CurrentUserId

MAX_ALERTS = 20

router = APIRouter(tags=["me"])


@router.get("/me/favourites", response_model=list[CarSummary])
def list_favourites(user_id: CurrentUserId, db: Db):
    return cars.favourites(db, user_id)


@router.put("/me/favourites/{car_id}", status_code=204)
def add_favourite(car_id: UUID, user_id: CurrentUserId, db: Db) -> None:
    db.execute(
        "INSERT INTO favourites (user_id, car_id) VALUES (%s, %s) ON CONFLICT DO NOTHING",
        (user_id, car_id),
    )


@router.delete("/me/favourites/{car_id}", status_code=204)
def remove_favourite(car_id: UUID, user_id: CurrentUserId, db: Db) -> None:
    db.execute("DELETE FROM favourites WHERE user_id = %s AND car_id = %s", (user_id, car_id))


@router.post("/me/price-alerts", status_code=201, response_model=PriceAlert)
def create_alert(filters: SearchCriteria, user_id: CurrentUserId, db: Db):
    alert = db.execute(
        """
        INSERT INTO price_alerts (user_id, filters)
        SELECT %(user)s, %(filters)s WHERE (SELECT count(*) FROM price_alerts WHERE user_id = %(user)s) < %(limit)s
        RETURNING id, filters, created_at
        """,
        {
            "user": user_id,
            "filters": Jsonb(filters.model_dump(mode="json", by_alias=True, exclude_defaults=True)),
            "limit": MAX_ALERTS,
        },
    ).fetchone()
    if alert is None:
        raise HTTPException(409, f"No more than {MAX_ALERTS} price alerts are allowed")
    return alert


@router.get("/me/price-alerts/changes", response_model=PriceChanges)
def list_price_changes(since: AwareDatetime, user_id: CurrentUserId, db: Db):
    checked_at = cars.price_check_time(db)
    rows = db.execute("SELECT filters FROM price_alerts WHERE user_id = %s", (user_id,)).fetchall()
    alerts = [SearchCriteria.model_validate(row["filters"]) for row in rows]
    return {"checked_at": checked_at, "changes": cars.price_drops(db, alerts, since, checked_at)}


@router.delete("/me/price-alerts/{alert_id}", status_code=204)
def delete_alert(alert_id: UUID, user_id: CurrentUserId, db: Db) -> None:
    deleted = db.execute("DELETE FROM price_alerts WHERE id = %s AND user_id = %s", (alert_id, user_id))
    if deleted.rowcount == 0:
        raise HTTPException(404, "Price alert not found")


@router.post("/viewing-requests", status_code=201, response_model=ViewingRequest)
def create_viewing_request(body: ViewingRequestCreate, user_id: CurrentUserId, db: Db):
    return db.execute(
        """
        INSERT INTO viewing_requests (user_id, car_id, preferred_time, message)
        VALUES (%s, %s, %s, %s)
        RETURNING id, car_id, preferred_time, message, status, created_at
        """,
        (user_id, body.car_id, body.preferred_time, body.message),
    ).fetchone()
