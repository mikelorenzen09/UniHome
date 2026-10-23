CREATE TABLE IF NOT EXISTS accommodations (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    address VARCHAR(200) NOT NULL,
    monthly_rent NUMERIC(10, 2) NOT NULL CHECK (monthly_rent > 0),
    available BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO accommodations (title, address, monthly_rent, available)
VALUES ('Room near VIA', 'Banegardsgade 12, Horsens', 3500.00, TRUE);