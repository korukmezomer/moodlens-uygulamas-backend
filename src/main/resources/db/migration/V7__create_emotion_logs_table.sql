CREATE TABLE emotion_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    photo_id BIGINT REFERENCES photos(id) ON DELETE SET NULL,
    detected_emotion_id SMALLINT NOT NULL REFERENCES emotions(id),
    confidence FLOAT NOT NULL,
    raw_output JSONB,
    latitude NUMERIC(9,6) NOT NULL,
    longitude NUMERIC(9,6) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT now() NOT NULL
);

CREATE INDEX idx_emotion_logs_user_created ON emotion_logs(user_id, created_at DESC);
CREATE INDEX idx_emotion_logs_emotion ON emotion_logs(detected_emotion_id);
CREATE INDEX idx_emotion_logs_location ON emotion_logs(latitude, longitude);

