from datetime import datetime
from uuid import UUID

from psycopg import Connection

from app.schemas import CarQuery, SearchCriteria, Sort

PAGE_SIZE = 20
HISTOGRAM_BUCKETS = 20

SUMMARY_COLUMNS = """
    cars.id, make, model, year, price, market_price, mileage_km, fuel, gearbox, body_type, location, model_url,
    (SELECT url FROM car_images WHERE car_id = cars.id ORDER BY position LIMIT 1) AS image_url
"""

ORDER_BY = {
    Sort.NEWEST: "created_at DESC",
    Sort.PRICE_ASC: "price",
    Sort.PRICE_DESC: "price DESC",
    Sort.MILEAGE_ASC: "mileage_km",
    Sort.YEAR_DESC: "year DESC",
}


def build_filter(criteria: SearchCriteria) -> tuple[str, list]:
    candidates = [
        ("body_type = ANY(%s)", criteria.body_type or None),
        ("fuel = ANY(%s)", criteria.fuel or None),
        ("price >= %s", criteria.price_min),
        ("price <= %s", criteria.price_max),
        ("lower(location) = lower(%s)", criteria.location),
        ("lower(make) = lower(%s)", criteria.make),
        ("lower(model) = lower(%s)", criteria.model),
    ]
    active = [(condition, value) for condition, value in candidates if value is not None]
    conditions = [condition for condition, _ in active]
    if criteria.ar_only:
        conditions.append("model_url IS NOT NULL")
    return " AND ".join(conditions) or "TRUE", [value for _, value in active]


def count(db: Connection, criteria: SearchCriteria) -> int:
    where, parameters = build_filter(criteria)
    return db.execute(f"SELECT count(*) AS total FROM cars WHERE {where}", parameters).fetchone()["total"]


def search(db: Connection, query: CarQuery) -> list[dict]:
    where, parameters = build_filter(query)
    return db.execute(
        f"SELECT {SUMMARY_COLUMNS} FROM cars WHERE {where} ORDER BY {ORDER_BY[query.sort]}, id LIMIT %s OFFSET %s",
        [*parameters, PAGE_SIZE, (query.page - 1) * PAGE_SIZE],
    ).fetchall()


def price_histogram(db: Connection, criteria: SearchCriteria) -> dict:
    where, parameters = build_filter(criteria.model_copy(update={"price_min": None, "price_max": None}))
    rows = db.execute(
        f"""
        WITH matching AS (SELECT price FROM cars WHERE {where}),
        bounds AS (SELECT min(price) AS low, max(price) AS high FROM matching)
        SELECT low, high, width_bucket(price, low, high + 1, %s) AS bucket, count(*) AS cars
        FROM matching CROSS JOIN bounds
        GROUP BY low, high, bucket
        """,
        [*parameters, HISTOGRAM_BUCKETS],
    ).fetchall()
    if not rows:
        return {"min": None, "max": None, "buckets": []}
    buckets = [0] * HISTOGRAM_BUCKETS
    for row in rows:
        buckets[row["bucket"] - 1] = row["cars"]
    return {"min": rows[0]["low"], "max": rows[0]["high"], "buckets": buckets}


def locations(db: Connection) -> list[str]:
    return [row["location"] for row in db.execute("SELECT DISTINCT location FROM cars ORDER BY location")]


def find(db: Connection, car_id: UUID) -> dict | None:
    return db.execute(
        """
        SELECT cars.*, to_jsonb(dealers) AS dealer,
            ARRAY(SELECT url FROM car_images WHERE car_id = cars.id ORDER BY position) AS images
        FROM cars JOIN dealers ON dealers.id = dealer_id
        WHERE cars.id = %s
        """,
        (car_id,),
    ).fetchone()


def favourites(db: Connection, user_id: UUID) -> list[dict]:
    return db.execute(
        f"""
        SELECT {SUMMARY_COLUMNS} FROM cars JOIN favourites ON favourites.car_id = cars.id
        WHERE user_id = %s ORDER BY favourites.created_at DESC
        """,
        (user_id,),
    ).fetchall()


def price_check_time(db: Connection) -> datetime:
    # Changes in transactions that are still open are stamped later than this, so the next check covers them.
    return db.execute(
        "SELECT least(now(), min(xact_start)) AS checked_at FROM pg_stat_activity WHERE datname = current_database()"
    ).fetchone()["checked_at"]


def price_drops(db: Connection, alerts: list[SearchCriteria], since: datetime, until: datetime) -> list[dict]:
    if not alerts:
        return []
    filters = [build_filter(alert) for alert in alerts]
    matches_any = " OR ".join(f"({where})" for where, _ in filters)
    parameters = [value for _, values in filters for value in values]
    price_at = """
        SELECT price, changed_at FROM car_price_history
        WHERE car_id = matching.id AND changed_at <= %s
        ORDER BY changed_at DESC, id DESC LIMIT 1
    """
    return db.execute(
        f"""
        WITH matching AS (SELECT id, make, model FROM cars WHERE {matches_any})
        SELECT matching.id AS car_id, make, model,
            old.price AS old_price, new.price AS new_price, new.changed_at
        FROM matching CROSS JOIN LATERAL ({price_at}) AS old CROSS JOIN LATERAL ({price_at}) AS new
        WHERE new.price < old.price
        ORDER BY new.changed_at
        """,
        [*parameters, since, until],
    ).fetchall()
