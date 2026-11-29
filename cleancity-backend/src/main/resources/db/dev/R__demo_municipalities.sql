INSERT INTO municipalities (id, code, name)
VALUES
    (1, 'BHOPAL-DEMO', 'Bhopal (Demo)'),
    (2, 'INDORE-DEMO', 'Indore (Demo)')
AS new
ON DUPLICATE KEY UPDATE
    code = new.code,
    name = new.name;
