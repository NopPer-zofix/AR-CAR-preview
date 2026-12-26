from datetime import datetime
from enum import StrEnum
from typing import Annotated, Self
from uuid import UUID

from pydantic import (
    AfterValidator,
    AwareDatetime,
    BaseModel,
    ConfigDict,
    EmailStr,
    Field,
    FutureDatetime,
    StringConstraints,
    model_validator,
)
from pydantic.alias_generators import to_camel

Price = Annotated[int, Field(ge=0, le=100_000_000)]
Name = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=80)]
Email = Annotated[EmailStr, AfterValidator(str.lower)]


class ApiModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class RequestModel(ApiModel):
    model_config = ConfigDict(extra="forbid")


class FieldError(ApiModel):
    field: str | None
    message: str


class ErrorBody(ApiModel):
    """Every error has this shape. Only invalid requests (422) list the fields."""

    detail: str
    errors: list[FieldError] = []


class BodyType(StrEnum):
    SEDAN = "sedan"
    HATCHBACK = "hatchback"
    SUV = "suv"
    ESTATE = "estate"


class Fuel(StrEnum):
    PETROL = "petrol"
    DIESEL = "diesel"
    HYBRID = "hybrid"
    ELECTRIC = "electric"


class Sort(StrEnum):
    NEWEST = "newest"
    PRICE_ASC = "priceAsc"
    PRICE_DESC = "priceDesc"
    MILEAGE_ASC = "mileageAsc"
    YEAR_DESC = "yearDesc"


class SearchCriteria(RequestModel):
    body_type: list[BodyType] = []
    price_min: Price | None = None
    price_max: Price | None = None
    fuel: list[Fuel] = []
    ar_only: bool = False
    location: Name | None = None
    make: Name | None = None
    model: Name | None = None

    @model_validator(mode="after")
    def check_price_range(self) -> Self:
        if self.price_min is not None and self.price_max is not None and self.price_min > self.price_max:
            raise ValueError("priceMin must not exceed priceMax")
        return self


class CarQuery(SearchCriteria):
    sort: Sort = Sort.NEWEST
    page: int = Field(1, ge=1, le=10_000)


class CarSummary(ApiModel):
    id: UUID
    make: str
    model: str
    year: int
    price: int
    market_price: int
    mileage_km: int
    fuel: Fuel
    gearbox: str
    body_type: BodyType
    location: str
    image_url: str | None
    model_url: str | None


class CarPage(ApiModel):
    items: list[CarSummary]
    page: int
    page_size: int
    total: int


class Dealer(ApiModel):
    id: UUID
    name: str
    phone: str
    email: str
    address: str
    city: str


class CarDetail(ApiModel):
    id: UUID
    make: str
    model: str
    year: int
    price: int
    market_price: int
    mileage_km: int
    fuel: Fuel
    gearbox: str
    power_kw: int
    body_type: BodyType
    colour: str
    owners: int
    location: str
    equipment: list[str]
    images: list[str]
    model_url: str | None
    dealer: Dealer


class CarCount(ApiModel):
    count: int


class PriceHistogram(ApiModel):
    min: int | None
    max: int | None
    buckets: list[int]


class LoginRequest(RequestModel):
    email: Email
    password: str = Field(min_length=1, max_length=128)


class RegisterRequest(RequestModel):
    email: Email
    password: str = Field(min_length=8, max_length=128)
    display_name: Name


class GoogleRequest(RequestModel):
    id_token: str = Field(min_length=1, max_length=8192)


class RefreshRequest(RequestModel):
    refresh_token: str = Field(min_length=1, max_length=256)


class Tokens(ApiModel):
    access_token: str
    refresh_token: str
    expires_in: int


class PriceAlert(ApiModel):
    id: UUID
    filters: SearchCriteria
    created_at: datetime


class PriceChange(ApiModel):
    car_id: UUID
    make: str
    model: str
    old_price: int
    new_price: int
    changed_at: datetime


class PriceChanges(ApiModel):
    checked_at: datetime
    changes: list[PriceChange]


class ViewingRequestCreate(RequestModel):
    car_id: UUID
    preferred_time: Annotated[AwareDatetime, FutureDatetime] | None = None
    message: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=1000)]


class ViewingRequest(ApiModel):
    id: UUID
    car_id: UUID
    preferred_time: datetime | None
    message: str
    status: str
    created_at: datetime
