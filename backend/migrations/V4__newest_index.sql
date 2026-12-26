-- Listings sort by newest first by default.
CREATE INDEX cars_newest_idx ON cars (created_at DESC, id);
