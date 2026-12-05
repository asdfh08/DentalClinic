-- Обновление существующей базы. Все прежние строки сохраняются.
BEGIN;
CREATE TABLE IF NOT EXISTS branches (
 id SERIAL PRIMARY KEY,
 name VARCHAR(120) NOT NULL CHECK (char_length(trim(name)) BETWEEN 3 AND 120),
 address VARCHAR(255) NOT NULL CHECK (char_length(trim(address)) BETWEEN 5 AND 255),
 phone VARCHAR(20) NOT NULL CHECK (phone ~ '^\+?[0-9]{10,15}$'),
 UNIQUE(name, address)
);
ALTER TABLE dentists ADD COLUMN IF NOT EXISTS branch_id INTEGER
 REFERENCES branches(id) ON DELETE RESTRICT;
CREATE INDEX IF NOT EXISTS idx_dentists_branch ON dentists(branch_id);

INSERT INTO branches(name,address,phone) VALUES
 ('Центральный', 'Москва, ул. Садовая, д. 10', '+74951234567'),
 ('Северный', 'Москва, ул. Северная, д. 25', '+74957654321')
ON CONFLICT (name,address) DO NOTHING;
COMMIT;
