-- Справочник филиалов (КР №3). Филиалы врачей до сих пор хранились строкой dentists.branch.
-- Эта миграция только ДОБАВЛЯЕТ: создаёт таблицу, переносит в неё существующие названия
-- и связывает врачей через dentists.branch_id. Строку dentists.branch не трогаем,
-- чтобы код врачей продолжал работать, пока он не переведён на ссылку.

CREATE TABLE branches (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    code       VARCHAR(20)  NOT NULL,
    name       VARCHAR(120) NOT NULL,
    city       VARCHAR(80)  NOT NULL,
    address    VARCHAR(200) NOT NULL,
    phone      VARCHAR(30),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version    BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_branches_code UNIQUE (code),
    CONSTRAINT chk_branches_name CHECK (char_length(trim(name)) >= 2)
);
CREATE UNIQUE INDEX uq_branches_name_lower ON branches (lower(name));
CREATE INDEX idx_branches_active ON branches (active);

-- Филиалы из существующих врачей. Город и адрес — заглушки, их нужно уточнить в приложении.
INSERT INTO branches (code, name, city, address)
SELECT 'BR-' || lpad((row_number() OVER (ORDER BY s.branch))::text, 3, '0'),
       s.branch, 'Москва', 'Адрес уточняется'
FROM (SELECT DISTINCT branch FROM dentists) AS s;

ALTER TABLE dentists ADD COLUMN branch_id UUID REFERENCES branches (id) ON DELETE RESTRICT;

UPDATE dentists AS d
SET branch_id = b.id
FROM branches AS b
WHERE lower(b.name) = lower(d.branch);

CREATE INDEX idx_dentists_branch ON dentists (branch_id);
