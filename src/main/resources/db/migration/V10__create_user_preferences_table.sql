CREATE TABLE user_preferences (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    prefer_quiet BOOLEAN DEFAULT true NOT NULL,
    max_distance_meters INT DEFAULT 5000 NOT NULL,
    preferred_tags TEXT[]
);

