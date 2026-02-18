-- İsimsiz mekanları veritabanından temizle
DELETE FROM places 
WHERE name IS NULL 
   OR TRIM(name) = '' 
   OR LOWER(TRIM(name)) IN ('isimsiz mekan', 'unnamed place', 'unnamed', 'isimsiz', 'bilinmeyen mekan', 'unknown place')
   OR LENGTH(TRIM(name)) < 3;

-- İsimsiz mekanlara referans veren recommendation'ları da temizle
DELETE FROM recommendations 
WHERE place_id IN (
    SELECT id FROM places 
    WHERE name IS NULL 
       OR TRIM(name) = '' 
       OR LOWER(TRIM(name)) IN ('isimsiz mekan', 'unnamed place', 'unnamed', 'isimsiz', 'bilinmeyen mekan', 'unknown place')
       OR LENGTH(TRIM(name)) < 3
);

-- "Park" gibi çok genel isimleri de temizle (opsiyonel - yorum satırından çıkarabilirsiniz)
-- DELETE FROM places WHERE LOWER(TRIM(name)) IN ('park', 'mekan', 'place', 'yer', 'location');

