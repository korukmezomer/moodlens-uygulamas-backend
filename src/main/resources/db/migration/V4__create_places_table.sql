CREATE TABLE places (
    id BIGSERIAL PRIMARY KEY,
    external_id TEXT,
    name TEXT NOT NULL,
    description TEXT,
    address TEXT,
    latitude NUMERIC(9,6) NOT NULL,
    longitude NUMERIC(9,6) NOT NULL,
    tags TEXT[],
    rating FLOAT,
    open_hours JSONB,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT now() NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT now()
);

CREATE INDEX idx_places_external_id ON places(external_id);
CREATE INDEX idx_places_location ON places(latitude, longitude);
-- Spatial index için PostGIS extension gerekli (opsiyonel)
-- CREATE INDEX idx_places_geo ON places USING GIST (ST_MakePoint(longitude, latitude));

