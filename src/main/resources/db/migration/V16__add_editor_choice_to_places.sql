-- Önce nullable olarak ekle
ALTER TABLE places ADD COLUMN IF NOT EXISTS is_editor_choice BOOLEAN;

-- Mevcut kayıtları false yap
UPDATE places SET is_editor_choice = false WHERE is_editor_choice IS NULL;

-- Şimdi NOT NULL constraint ekle
ALTER TABLE places ALTER COLUMN is_editor_choice SET NOT NULL;
ALTER TABLE places ALTER COLUMN is_editor_choice SET DEFAULT false;

-- Index oluştur
CREATE INDEX IF NOT EXISTS idx_places_editor_choice ON places(is_editor_choice) WHERE is_editor_choice = true;

