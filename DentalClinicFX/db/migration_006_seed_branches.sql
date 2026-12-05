-- Если таблица филиалов пустая, создаёт два стартовых филиала,
-- затем назначает филиалы врачам без филиала (по кругу).
BEGIN;
INSERT INTO branches(name, address, phone)
SELECT * FROM (VALUES
  ('Центральный', 'Москва, ул. Садовая, д. 10', '+74951234567'),
  ('Северный', 'Москва, ул. Северная, д. 25', '+74957654321')
) AS v(name, address, phone)
WHERE NOT EXISTS (SELECT 1 FROM branches);

WITH b AS (SELECT array_agg(id ORDER BY id) AS ids FROM branches),
     n AS (SELECT id, row_number() OVER (ORDER BY id) AS rn FROM dentists WHERE branch_id IS NULL)
UPDATE dentists d
SET branch_id = b.ids[1 + ((n.rn - 1) % cardinality(b.ids))::int]
FROM n, b
WHERE d.id = n.id AND cardinality(b.ids) > 0;
COMMIT;
