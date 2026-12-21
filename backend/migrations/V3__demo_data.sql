INSERT INTO dealers (id, name, phone, email, address, city) VALUES
    ('00000000-0000-4000-8000-000000000001', 'Demo Motors Nicosia', '+357 00 000001', 'nicosia@example.com', '1 Demo Street', 'Nicosia'),
    ('00000000-0000-4000-8000-000000000002', 'Demo Motors Limassol', '+357 00 000002', 'limassol@example.com', '2 Demo Street', 'Limassol'),
    ('00000000-0000-4000-8000-000000000003', 'Demo Motors Larnaca', '+357 00 000003', 'larnaca@example.com', '3 Demo Street', 'Larnaca');

INSERT INTO cars (
    id, dealer_id, make, model, year, price, market_price, mileage_km, fuel, gearbox,
    power_kw, body_type, colour, owners, location, equipment, model_url, created_at
)
SELECT
    ('00000000-0000-4000-9000-' || lpad(n::text, 12, '0'))::uuid,
    dealers.id, make, model, year, price, market_price, mileage_km, fuel, gearbox,
    power_kw, body_type, colour, owners, dealers.city,
    CASE
        WHEN price >= 30000 THEN ARRAY['Air conditioning', 'Bluetooth', 'Parking camera', 'Leather seats', 'Adaptive cruise control']
        WHEN price >= 18000 THEN ARRAY['Air conditioning', 'Bluetooth', 'Parking camera', 'Cruise control']
        ELSE ARRAY['Air conditioning', 'Bluetooth']
    END,
    CASE WHEN body_type <> 'estate' THEN 'models/' || body_type || '.glb' END,
    now() - n * interval '1 day'
FROM (VALUES
    (1, 'Toyota', 'Yaris', 2021, 14900, 16800, 38000, 'hybrid', 'automatic', 85, 'hatchback', 'Red', 1),
    (2, 'Toyota', 'Corolla', 2020, 17500, 17900, 52000, 'hybrid', 'automatic', 90, 'hatchback', 'White', 1),
    (3, 'Toyota', 'RAV4', 2022, 33900, 36500, 29000, 'hybrid', 'automatic', 163, 'suv', 'Grey', 1),
    (4, 'Volkswagen', 'Golf', 2019, 15400, 16900, 74000, 'petrol', 'manual', 96, 'hatchback', 'Blue', 2),
    (5, 'Volkswagen', 'Passat', 2018, 14200, 14500, 118000, 'diesel', 'automatic', 110, 'estate', 'Black', 2),
    (6, 'Volkswagen', 'Tiguan', 2021, 28700, 28100, 41000, 'petrol', 'automatic', 110, 'suv', 'White', 1),
    (7, 'BMW', '320i', 2020, 27900, 31500, 56000, 'petrol', 'automatic', 135, 'sedan', 'Black', 1),
    (8, 'BMW', '320i', 2018, 21500, 22400, 92000, 'petrol', 'automatic', 135, 'sedan', 'White', 2),
    (9, 'BMW', 'X3', 2021, 42900, 43900, 37000, 'diesel', 'automatic', 140, 'suv', 'Blue', 1),
    (10, 'BMW', 'i4', 2023, 49900, 54800, 18000, 'electric', 'automatic', 250, 'sedan', 'Grey', 1),
    (11, 'Mercedes-Benz', 'C 200', 2019, 25900, 26700, 68000, 'petrol', 'automatic', 135, 'sedan', 'Silver', 2),
    (12, 'Mercedes-Benz', 'A 180', 2020, 21900, 22100, 47000, 'petrol', 'automatic', 100, 'hatchback', 'Red', 1),
    (13, 'Mercedes-Benz', 'GLC 220 d', 2021, 44500, 48900, 39000, 'diesel', 'automatic', 143, 'suv', 'Black', 1),
    (14, 'Audi', 'A3', 2020, 20900, 22900, 51000, 'petrol', 'automatic', 110, 'hatchback', 'Grey', 1),
    (15, 'Audi', 'A4', 2019, 23500, 23900, 79000, 'diesel', 'automatic', 110, 'sedan', 'Blue', 2),
    (16, 'Audi', 'Q5', 2020, 36900, 36200, 58000, 'diesel', 'automatic', 150, 'suv', 'White', 1),
    (17, 'Nissan', 'Qashqai', 2019, 16900, 18900, 66000, 'petrol', 'manual', 103, 'suv', 'Red', 2),
    (18, 'Nissan', 'Leaf', 2020, 15900, 17400, 43000, 'electric', 'automatic', 110, 'hatchback', 'White', 1),
    (19, 'Hyundai', 'Tucson', 2022, 27500, 28400, 31000, 'hybrid', 'automatic', 169, 'suv', 'Grey', 1),
    (20, 'Hyundai', 'i20', 2021, 12900, 13300, 36000, 'petrol', 'manual', 74, 'hatchback', 'Blue', 1),
    (21, 'Kia', 'Sportage', 2022, 28900, 32500, 27000, 'hybrid', 'automatic', 169, 'suv', 'Black', 1),
    (22, 'Kia', 'Ceed', 2020, 14500, 14900, 49000, 'petrol', 'manual', 88, 'estate', 'Silver', 1),
    (23, 'Mazda', '3', 2021, 18900, 19600, 34000, 'petrol', 'manual', 90, 'sedan', 'Red', 1),
    (24, 'Mazda', 'CX-5', 2020, 23900, 26900, 55000, 'petrol', 'automatic', 121, 'suv', 'Red', 1),
    (25, 'Honda', 'Civic', 2019, 16500, 16900, 71000, 'petrol', 'manual', 93, 'hatchback', 'Black', 2),
    (26, 'Ford', 'Focus', 2019, 12700, 14300, 83000, 'diesel', 'manual', 88, 'estate', 'Blue', 2),
    (27, 'Ford', 'Kuga', 2021, 25900, 26300, 42000, 'hybrid', 'automatic', 165, 'suv', 'White', 1),
    (28, 'Skoda', 'Octavia', 2020, 17900, 19900, 61000, 'diesel', 'automatic', 110, 'estate', 'Grey', 1),
    (29, 'Tesla', 'Model 3', 2022, 32900, 36800, 35000, 'electric', 'automatic', 208, 'sedan', 'White', 1),
    (30, 'Volvo', 'XC60', 2021, 39900, 40700, 44000, 'hybrid', 'automatic', 186, 'suv', 'Silver', 1)
) AS car (n, make, model, year, price, market_price, mileage_km, fuel, gearbox, power_kw, body_type, colour, owners)
JOIN dealers ON dealers.id = ('00000000-0000-4000-8000-' || lpad((n % 3 + 1)::text, 12, '0'))::uuid;

INSERT INTO car_images (car_id, url, position)
SELECT id, 'images/' || body_type || '.png', 0 FROM cars;
