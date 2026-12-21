CREATE TABLE users (
    id uuid PRIMARY KEY DEFAULT uuidv7(),
    email text NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash text,
    google_sub text UNIQUE,
    display_name text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (password_hash IS NOT NULL OR google_sub IS NOT NULL)
);

CREATE TABLE dealers (
    id uuid PRIMARY KEY DEFAULT uuidv7(),
    name text NOT NULL,
    phone text NOT NULL,
    email text NOT NULL,
    address text NOT NULL,
    city text NOT NULL
);

CREATE TABLE cars (
    id uuid PRIMARY KEY DEFAULT uuidv7(),
    dealer_id uuid NOT NULL REFERENCES dealers (id),
    make text NOT NULL,
    model text NOT NULL,
    year integer NOT NULL,
    price integer NOT NULL CHECK (price > 0),
    market_price integer NOT NULL CHECK (market_price > 0),
    mileage_km integer NOT NULL CHECK (mileage_km >= 0),
    fuel text NOT NULL CHECK (fuel IN ('petrol', 'diesel', 'hybrid', 'electric')),
    gearbox text NOT NULL CHECK (gearbox IN ('manual', 'automatic')),
    power_kw integer NOT NULL CHECK (power_kw > 0),
    body_type text NOT NULL CHECK (body_type IN ('sedan', 'hatchback', 'suv', 'estate')),
    colour text NOT NULL,
    owners integer NOT NULL CHECK (owners >= 0),
    location text NOT NULL,
    equipment text[] NOT NULL DEFAULT '{}',
    model_url text,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX cars_make_model_idx ON cars (lower(make), lower(model));
CREATE INDEX cars_price_idx ON cars (price);
CREATE INDEX cars_body_type_fuel_idx ON cars (body_type, fuel);

CREATE TABLE car_images (
    id uuid PRIMARY KEY DEFAULT uuidv7(),
    car_id uuid NOT NULL REFERENCES cars (id) ON DELETE CASCADE,
    url text NOT NULL,
    position integer NOT NULL,
    UNIQUE (car_id, position)
);

CREATE TABLE car_price_history (
    id uuid PRIMARY KEY DEFAULT uuidv7(),
    car_id uuid NOT NULL REFERENCES cars (id) ON DELETE CASCADE,
    price integer NOT NULL,
    changed_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX car_price_history_car_idx ON car_price_history (car_id, changed_at);

CREATE FUNCTION record_car_price() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO car_price_history (car_id, price) VALUES (NEW.id, NEW.price);
    RETURN NULL;
END;
$$;

CREATE TRIGGER cars_price_inserted AFTER INSERT ON cars
FOR EACH ROW EXECUTE FUNCTION record_car_price();

CREATE TRIGGER cars_price_changed AFTER UPDATE OF price ON cars
FOR EACH ROW WHEN (OLD.price IS DISTINCT FROM NEW.price) EXECUTE FUNCTION record_car_price();

CREATE TABLE favourites (
    user_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    car_id uuid NOT NULL REFERENCES cars (id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, car_id)
);

CREATE TABLE price_alerts (
    id uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    filters jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX price_alerts_user_idx ON price_alerts (user_id);

CREATE TABLE viewing_requests (
    id uuid PRIMARY KEY DEFAULT uuidv7(),
    user_id uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    car_id uuid NOT NULL REFERENCES cars (id) ON DELETE CASCADE,
    preferred_time timestamptz,
    message text NOT NULL,
    status text NOT NULL DEFAULT 'new' CHECK (status IN ('new', 'confirmed', 'declined')),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE recognition_labels (
    label_index integer PRIMARY KEY,
    make text NOT NULL,
    model text NOT NULL
);
