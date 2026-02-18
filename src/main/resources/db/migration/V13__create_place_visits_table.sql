-- Kullanıcıların ziyaret ettikleri mekanlar
CREATE TABLE place_visits (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    place_external_id TEXT NOT NULL, -- Google Places ID (veri tabanına kaydetmediğimiz için)
    place_name TEXT NOT NULL,
    place_category TEXT,
    latitude NUMERIC(9,6) NOT NULL,
    longitude NUMERIC(9,6) NOT NULL,
    visited_at TIMESTAMP WITH TIME ZONE DEFAULT now() NOT NULL,
    rating INTEGER, -- 1-5 arası (opsiyonel)
    review TEXT -- Kullanıcı yorumu (opsiyonel)
);

CREATE INDEX idx_place_visits_user ON place_visits(user_id);
CREATE INDEX idx_place_visits_external_id ON place_visits(place_external_id);
CREATE INDEX idx_place_visits_user_date ON place_visits(user_id, visited_at DESC);

