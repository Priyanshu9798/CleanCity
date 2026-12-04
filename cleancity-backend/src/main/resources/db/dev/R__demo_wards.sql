INSERT INTO wards (id, municipality_id, code, name)
VALUES
    (48, 1, '48', 'Ward 48 (Demo)'),
    (52, 1, '52', 'Ward 52 (Demo)'),
    (1048, 2, '48', 'Ward 48 (Demo)'),
    (1052, 2, '52', 'Ward 52 (Demo)')
ON DUPLICATE KEY UPDATE
    municipality_id = VALUES(municipality_id),
    code = VALUES(code),
    name = VALUES(name);
