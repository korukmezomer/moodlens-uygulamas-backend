CREATE TABLE emotions (
    id SMALLINT PRIMARY KEY,
    key TEXT UNIQUE NOT NULL,
    display_name TEXT NOT NULL,
    description TEXT
);

-- Seed emotions
INSERT INTO emotions (id, key, display_name, description) VALUES
(1, 'happy', 'Mutlu', 'Pozitif ve neşeli ruh hali'),
(2, 'sad', 'Üzgün', 'Hüzünlü veya düşük ruh hali'),
(3, 'stressed', 'Stresli', 'Gergin veya endişeli ruh hali'),
(4, 'neutral', 'Nötr', 'Dengeli ve sakin ruh hali'),
(5, 'angry', 'Kızgın', 'Öfkeli veya sinirli ruh hali'),
(6, 'surprised', 'Şaşkın', 'Sürpriz veya şaşkınlık'),
(7, 'fearful', 'Korkulu', 'Korku veya endişe');

