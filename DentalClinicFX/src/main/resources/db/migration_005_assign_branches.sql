
WITH b AS (SELECT array_agg(id ORDER BY id) AS ids FROM branches),
     n AS (SELECT id, row_number() OVER (ORDER BY id) AS rn FROM dentists WHERE branch_id IS NULL)
UPDATE dentists d
SET branch_id = b.ids[1 + ((n.rn - 1) % cardinality(b.ids))::int]
FROM n, b
WHERE d.id = n.id AND cardinality(b.ids) > 0;
