from typing import Annotated
from uuid import UUID

from fastapi import APIRouter, HTTPException, Query

from app.database import Db
from app.repositories import cars
from app.schemas import CarCount, CarDetail, CarPage, CarQuery, PriceHistogram, SearchCriteria

router = APIRouter(prefix="/cars", tags=["cars"])


@router.get("", response_model=CarPage)
def list_cars(query: Annotated[CarQuery, Query()], db: Db):
    return {
        "items": cars.search(db, query),
        "page": query.page,
        "page_size": cars.PAGE_SIZE,
        "total": cars.count(db, query),
    }


@router.get("/count", response_model=CarCount)
def count_cars(criteria: Annotated[SearchCriteria, Query()], db: Db):
    return {"count": cars.count(db, criteria)}


@router.get("/price-histogram", response_model=PriceHistogram)
def price_histogram(criteria: Annotated[SearchCriteria, Query()], db: Db):
    return cars.price_histogram(db, criteria)


@router.get("/locations")
def list_locations(db: Db) -> list[str]:
    return cars.locations(db)


@router.get("/{car_id}", response_model=CarDetail)
def get_car(car_id: UUID, db: Db):
    car = cars.find(db, car_id)
    if car is None:
        raise HTTPException(404, "Car not found")
    return car
