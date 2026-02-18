ALTER TABLE users ADD COLUMN IF NOT EXISTS role TEXT DEFAULT 'USER' NOT NULL;

-- Update existing users to have USER role
UPDATE users SET role = 'USER' WHERE role IS NULL;

