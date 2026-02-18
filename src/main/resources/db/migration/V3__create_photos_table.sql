CREATE TABLE photos (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    storage_path TEXT,
    taken_at TIMESTAMP WITH TIME ZONE DEFAULT now() NOT NULL,
    device TEXT,
    width INT,
    height INT
);

CREATE INDEX idx_photos_user ON photos(user_id);

