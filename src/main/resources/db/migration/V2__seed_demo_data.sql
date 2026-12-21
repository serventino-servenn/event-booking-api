-- Password for both demo accounts below: Password123! (BCrypt hash)
INSERT INTO users (email, password_hash, role) VALUES
    ('admin@eventbooking.local', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_ADMIN'),
    ('demo@eventbooking.local', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ROLE_USER')
ON CONFLICT (email) DO NOTHING;

INSERT INTO venues (name, location, capacity, base_rate_cents) VALUES
    ('Peachtree Grand Ballroom', 'Atlanta, GA', 350, 250000),
    ('Buckhead Rooftop Terrace', 'Atlanta, GA', 120, 140000),
    ('Midtown Executive Loft', 'Atlanta, GA', 60, 85000)
ON CONFLICT DO NOTHING;
