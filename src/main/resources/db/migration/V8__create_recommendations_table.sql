CREATE TABLE recommendations (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    emotion_log_id BIGINT NOT NULL REFERENCES emotion_logs(id) ON DELETE CASCADE,
    place_id BIGINT NOT NULL REFERENCES places(id) ON DELETE CASCADE,
    score FLOAT NOT NULL,
    shown BOOLEAN DEFAULT true NOT NULL,
    clicked BOOLEAN DEFAULT false NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT now() NOT NULL
);

CREATE INDEX idx_recommendations_user ON recommendations(user_id);
CREATE INDEX idx_recommendations_emotion_log ON recommendations(emotion_log_id);
CREATE INDEX idx_recommendations_place ON recommendations(place_id);
CREATE INDEX idx_recommendations_score ON recommendations(score DESC);

