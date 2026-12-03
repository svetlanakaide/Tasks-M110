INSERT INTO users (username, email, password_hash, system_role)
VALUES (
           'admin',
           'admin@example.com',
           '$2a$10$.2W6eABkjyR6zdOgRrbMt.DqQCa.ldOGpxwZw8JNCkBzpbj1uozxm',
           'ADMIN'
       )
ON CONFLICT (username) DO NOTHING;