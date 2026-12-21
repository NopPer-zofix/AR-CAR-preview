import pytest

CARS = "/api/v1/cars"
FIRST_CAR = f"{CARS}/00000000-0000-4000-9000-000000000001"


def test_list_is_paged_without_overlap(client):
    first = client.get(CARS).json()
    second = client.get(CARS, params={"page": 2}).json()

    assert first["total"] == second["total"] == 30
    assert (len(first["items"]), len(second["items"])) == (20, 10)
    assert len({car["id"] for car in first["items"] + second["items"]}) == 30


def test_filters_combine(client):
    params = {"bodyType": ["suv", "sedan"], "fuel": "petrol", "priceMin": 20000, "priceMax": 28000, "arOnly": True}
    cars = client.get(CARS, params=params).json()["items"]

    assert cars
    for car in cars:
        assert car["bodyType"] in {"suv", "sedan"}
        assert car["fuel"] == "petrol"
        assert 20000 <= car["price"] <= 28000
        assert car["modelUrl"]


def test_make_model_and_location_ignore_case(client):
    cars = client.get(CARS, params={"make": "bmw", "model": "320I"}).json()["items"]
    assert {(car["make"], car["model"]) for car in cars} == {("BMW", "320i")}
    assert client.get(f"{CARS}/count", params={"location": "nicosia"}).json() == {"count": 10}


@pytest.mark.parametrize(
    ("sort", "field", "reverse"),
    [
        ("priceAsc", "price", False),
        ("priceDesc", "price", True),
        ("mileageAsc", "mileageKm", False),
        ("yearDesc", "year", True),
    ],
)
def test_sorting(client, sort, field, reverse):
    values = [car[field] for car in client.get(CARS, params={"sort": sort}).json()["items"]]
    assert values == sorted(values, reverse=reverse)


@pytest.mark.parametrize(
    "params",
    [
        {"bodyType": "boat"},
        {"priceMin": -1},
        {"priceMin": 20, "priceMax": 10},
        {"priceMax": 10**12},
        {"page": 0},
        {"sort": "price; DROP TABLE cars"},
        {"unknown": "x"},
        {"make": "\x00"},
    ],
)
def test_invalid_parameters_are_rejected(client, params):
    assert client.get(CARS, params=params).status_code == 422


def test_injection_text_is_only_data(client):
    assert client.get(f"{CARS}/count", params={"make": "' OR 1=1 --"}).json() == {"count": 0}


def test_count_matches_list(client):
    params = {"fuel": ["hybrid", "electric"]}
    total = client.get(CARS, params=params).json()["total"]
    assert client.get(f"{CARS}/count", params=params).json() == {"count": total}


def test_histogram_ignores_price_filter_and_covers_every_car(client):
    histogram = client.get(f"{CARS}/price-histogram", params={"fuel": "petrol", "priceMin": 20000}).json()
    count = client.get(f"{CARS}/count", params={"fuel": "petrol"}).json()["count"]

    assert len(histogram["buckets"]) == 20
    assert sum(histogram["buckets"]) == count
    assert histogram["min"] < 20000 < histogram["max"]


def test_histogram_edges(client):
    single = client.get(f"{CARS}/price-histogram", params={"make": "Tesla"}).json()
    assert (single["min"], single["max"], sum(single["buckets"])) == (32900, 32900, 1)
    empty = client.get(f"{CARS}/price-histogram", params={"make": "Nobody"}).json()
    assert empty == {"min": None, "max": None, "buckets": []}


def test_detail_and_its_files(client):
    car = client.get(FIRST_CAR).json()

    assert car["make"] == "Toyota"
    assert car["marketPrice"] == 16800
    assert car["dealer"]["city"] == car["location"]
    assert "Bluetooth" in car["equipment"]

    model = client.get(f"/api/v1/{car['modelUrl']}")
    assert model.headers["content-type"] == "model/gltf-binary"
    assert model.content[:4] == b"glTF"
    image = client.get(f"/api/v1/{car['images'][0]}")
    assert image.headers["content-type"] == "image/png"


def test_every_seeded_file_exists(client, db):
    urls = db.execute(
        "SELECT model_url FROM cars WHERE model_url IS NOT NULL UNION SELECT url FROM car_images"
    ).fetchall()
    for (url,) in urls:
        assert client.get(f"/api/v1/{url}").status_code == 200


def test_missing_car_and_bad_id(client):
    assert client.get(f"{CARS}/00000000-0000-4000-9000-999999999999").status_code == 404
    assert client.get(f"{CARS}/not-a-uuid").status_code == 422
