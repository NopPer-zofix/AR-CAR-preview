INSERT INTO dealers (id, name, phone, email, address, city) VALUES
    ('00000000-0000-4000-8000-000000000004', 'Demo Motors Paphos', '+357 00 000004', 'paphos@example.com', '4 Demo Street', 'Paphos');

INSERT INTO cars (
    id, dealer_id, make, model, year, price, market_price, mileage_km, fuel, gearbox,
    power_kw, body_type, colour, owners, location, equipment, model_url, created_at
)
SELECT
    ('00000000-0000-4000-9000-' || lpad(n::text, 12, '0'))::uuid,
    '00000000-0000-4000-8000-000000000004', make, model, year, price, market_price, mileage_km, fuel, gearbox,
    power_kw, body_type, colour, owners, 'Paphos', equipment,
    CASE WHEN body_type <> 'estate' THEN 'models/' || body_type || '.glb' END,
    now() - n * interval '1 day'
FROM (VALUES
    (31, 'Toyota', 'Yaris', 2019, 12400, 13900, 58000, 'petrol', 'manual', 82, 'hatchback', 'Silver', 2, ARRAY['Air conditioning', 'Bluetooth']),
    (32, 'Nissan', 'Leaf', 2021, 18400, 19100, 32000, 'electric', 'automatic', 110, 'hatchback', 'Blue', 1, ARRAY['Air conditioning', 'Bluetooth', 'Parking camera', 'Cruise control']),
    (33, 'Volkswagen', 'Golf', 2021, 19900, 20300, 45000, 'petrol', 'automatic', 110, 'hatchback', 'Grey', 1, ARRAY['Air conditioning', 'Bluetooth', 'Parking camera', 'Cruise control']),
    (34, 'Skoda', 'Octavia', 2021, 20900, 23400, 39000, 'diesel', 'automatic', 110, 'estate', 'White', 1, ARRAY['Air conditioning', 'Bluetooth', 'Parking camera', 'Cruise control'])
) AS car (n, make, model, year, price, market_price, mileage_km, fuel, gearbox, power_kw, body_type, colour, owners, equipment);

INSERT INTO car_images (car_id, url, position)
SELECT id, 'images/' || body_type || '.png', 0 FROM cars WHERE location = 'Paphos';
