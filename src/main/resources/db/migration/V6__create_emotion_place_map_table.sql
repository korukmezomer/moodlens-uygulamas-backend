CREATE TABLE emotion_place_map (
    id SERIAL PRIMARY KEY,
    emotion_id SMALLINT NOT NULL REFERENCES emotions(id) ON DELETE CASCADE,
    place_tag_id INT NOT NULL REFERENCES place_tags(id) ON DELETE CASCADE,
    weight FLOAT DEFAULT 1.0 NOT NULL,
    note TEXT
);

-- Seed emotion-place mappings
-- Happy -> social, live-music, bar, outdoor
INSERT INTO emotion_place_map (emotion_id, place_tag_id, weight, note) VALUES
(1, (SELECT id FROM place_tags WHERE tag = 'social'), 1.2, 'Happy users prefer social places'),
(1, (SELECT id FROM place_tags WHERE tag = 'live-music'), 1.3, 'Happy users enjoy live music'),
(1, (SELECT id FROM place_tags WHERE tag = 'outdoor'), 1.1, 'Happy users like outdoor activities'),
(1, (SELECT id FROM place_tags WHERE tag = 'bar'), 1.0, 'Happy users enjoy bars');

-- Sad -> quiet, cafe, bookstore, park
INSERT INTO emotion_place_map (emotion_id, place_tag_id, weight, note) VALUES
(2, (SELECT id FROM place_tags WHERE tag = 'quiet'), 1.4, 'Sad users need quiet places'),
(2, (SELECT id FROM place_tags WHERE tag = 'cafe'), 1.2, 'Sad users prefer calm cafes'),
(2, (SELECT id FROM place_tags WHERE tag = 'bookstore'), 1.3, 'Sad users like bookstores'),
(2, (SELECT id FROM place_tags WHERE tag = 'park'), 1.2, 'Sad users benefit from nature');

-- Stressed -> quiet, spa, yoga, park, outdoor
INSERT INTO emotion_place_map (emotion_id, place_tag_id, weight, note) VALUES
(3, (SELECT id FROM place_tags WHERE tag = 'quiet'), 1.5, 'Stressed users need quiet'),
(3, (SELECT id FROM place_tags WHERE tag = 'spa'), 1.4, 'Stressed users benefit from spa'),
(3, (SELECT id FROM place_tags WHERE tag = 'yoga'), 1.3, 'Stressed users like yoga'),
(3, (SELECT id FROM place_tags WHERE tag = 'park'), 1.2, 'Stressed users need nature'),
(3, (SELECT id FROM place_tags WHERE tag = 'outdoor'), 1.1, 'Stressed users benefit from outdoor');

-- Neutral -> popular places, cafe, restaurant
INSERT INTO emotion_place_map (emotion_id, place_tag_id, weight, note) VALUES
(4, (SELECT id FROM place_tags WHERE tag = 'cafe'), 1.0, 'Neutral users enjoy cafes'),
(4, (SELECT id FROM place_tags WHERE tag = 'restaurant'), 1.0, 'Neutral users like restaurants'),
(4, (SELECT id FROM place_tags WHERE tag = 'museum'), 1.1, 'Neutral users enjoy cultural places');

-- Angry -> quiet, park, outdoor, spa
INSERT INTO emotion_place_map (emotion_id, place_tag_id, weight, note) VALUES
(5, (SELECT id FROM place_tags WHERE tag = 'quiet'), 1.3, 'Angry users need quiet'),
(5, (SELECT id FROM place_tags WHERE tag = 'park'), 1.2, 'Angry users benefit from nature'),
(5, (SELECT id FROM place_tags WHERE tag = 'outdoor'), 1.1, 'Angry users need space'),
(5, (SELECT id FROM place_tags WHERE tag = 'spa'), 1.2, 'Angry users benefit from relaxation');

-- Surprised -> social, museum, gallery
INSERT INTO emotion_place_map (emotion_id, place_tag_id, weight, note) VALUES
(6, (SELECT id FROM place_tags WHERE tag = 'social'), 1.1, 'Surprised users enjoy social places'),
(6, (SELECT id FROM place_tags WHERE tag = 'museum'), 1.2, 'Surprised users like museums'),
(6, (SELECT id FROM place_tags WHERE tag = 'gallery'), 1.2, 'Surprised users enjoy galleries');

-- Fearful -> quiet, cafe, bookstore
INSERT INTO emotion_place_map (emotion_id, place_tag_id, weight, note) VALUES
(7, (SELECT id FROM place_tags WHERE tag = 'quiet'), 1.3, 'Fearful users need quiet'),
(7, (SELECT id FROM place_tags WHERE tag = 'cafe'), 1.1, 'Fearful users prefer calm cafes'),
(7, (SELECT id FROM place_tags WHERE tag = 'bookstore'), 1.2, 'Fearful users like bookstores');

