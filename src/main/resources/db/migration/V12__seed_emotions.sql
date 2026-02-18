-- Seed emotions table with common emotions
INSERT INTO emotions (id, key, display_name, description) VALUES
(1, 'happy', 'Mutlu', 'Pozitif ve neşeli ruh hali'),
(2, 'sad', 'Üzgün', 'Olumsuz ve hüzünlü ruh hali'),
(3, 'angry', 'Kızgın', 'Öfke ve sinir durumu'),
(4, 'surprised', 'Şaşkın', 'Beklenmedik durum karşısında'),
(5, 'fearful', 'Korkulu', 'Endişe ve korku durumu'),
(6, 'disgusted', 'İğrenmiş', 'Tiksinti ve hoşnutsuzluk'),
(7, 'neutral', 'Nötr', 'Duygusal olarak nötr durum')
ON CONFLICT (key) DO NOTHING;

