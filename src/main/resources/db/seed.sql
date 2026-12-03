INSERT INTO access_users (username, password_salt, password_hash) VALUES
    ('alice', 'alice-salt-2026', 'e91c00f48dd574a479152d06a37b919eff4669324e080aa7fc90de3a94e722b6'),
    ('bob', 'bob-salt-2026', '4316aa71d2a86d3572a169b043e7a1a18d2909b73f0d92756722f82d9e408a93');

INSERT INTO access_resources (title, maximum_volume) VALUES
    ('A', 100), ('A.B', 50), ('A.B.C', 20),
    ('A.A8B', 40), ('A.A8B.C', 30), ('A.A8B.C.f_d', 10);

INSERT INTO access_permissions (user_id, resource_id, action)
SELECT u.id, r.id, grants.action
FROM (VALUES ('alice', 'A', 'READ'), ('alice', 'A.B.C', 'WRITE'), ('alice', 'A.B.C', 'EXECUTE'),
             ('bob', 'A.A8B', 'READ'), ('bob', 'A.A8B', 'WRITE')) AS grants (username, title, action)
JOIN access_users u ON u.username = grants.username
JOIN access_resources r ON r.title = grants.title;
