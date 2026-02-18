CREATE TABLE place_tags (
    id SERIAL PRIMARY KEY,
    tag TEXT UNIQUE NOT NULL,
    description TEXT
);

-- Seed common place tags
INSERT INTO place_tags (tag, description) VALUES
('quiet', 'Sessiz ve sakin mekanlar'),
('cafe', 'Kafe ve kahve mekanları'),
('restaurant', 'Restoranlar'),
('park', 'Parklar ve yeşil alanlar'),
('outdoor', 'Açık hava mekanları'),
('indoor', 'Kapalı mekanlar'),
('social', 'Sosyal etkileşim mekanları'),
('dining', 'Yemek mekanları'),
('bookstore', 'Kitapçılar'),
('fitness', 'Spor ve fitness mekanları'),
('spa', 'Spa ve wellness mekanları'),
('yoga', 'Yoga stüdyoları'),
('museum', 'Müzeler'),
('gallery', 'Galeriler'),
('theatre', 'Tiyatrolar'),
('cinema', 'Sinemalar'),
('bar', 'Barlar'),
('pub', 'Pub''lar'),
('live-music', 'Canlı müzik mekanları'),
('quick', 'Hızlı servis mekanları');

