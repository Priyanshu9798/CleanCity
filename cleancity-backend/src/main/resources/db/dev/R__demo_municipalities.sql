INSERT INTO municipalities (id, code, name)
VALUES
    (1, 'BHOPAL-DEMO', 'Bhopal (Demo)'),
    (2, 'INDORE-DEMO', 'Indore (Demo)')
ON DUPLICATE KEY UPDATE
    code = VALUES(code),
    name = VALUES(name);
