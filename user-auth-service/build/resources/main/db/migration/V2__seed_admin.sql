-- Admin por defecto: admin@tienda.cl / admin123 (BCrypt cost 12)
INSERT INTO users (full_name, email, password, role)
VALUES (
    'Administrador Tienda',
    'admin@tienda.cl',
    '$2a$12$i4trOG84ZQYLf6RNGtdaReZ6k1DFO/k5X5HK8wRHRncptWsLNmfI6',
    'ADMIN'
)
ON CONFLICT (email) DO NOTHING;
