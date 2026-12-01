-- Tamaños (variantes) de producto con precio propio.
-- Ej: Torta Aurum 10/15/25 porciones. El backend es la fuente de verdad del precio,
-- así el total de un pedido NUNCA se calcula con lo que envía el navegador.
CREATE TABLE IF NOT EXISTS product_sizes (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    label VARCHAR(60) NOT NULL,
    price NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    CONSTRAINT uq_product_size UNIQUE (product_id, label)
);

INSERT INTO product_sizes (product_id, label, price)
SELECT p.id, v.label, v.price
FROM (
    VALUES
        ('Torta Aurum', '10 porciones', 40990.00), ('Torta Aurum', '15 porciones', 52990.00), ('Torta Aurum', '25 porciones', 76990.00),
        ('Torta de Hojarasca', '10 porciones', 38900.00), ('Torta de Hojarasca', '15 porciones', 49900.00), ('Torta de Hojarasca', '25 porciones', 72900.00),
        ('Torta Tres Leches', '10 porciones', 34900.00), ('Torta Tres Leches', '15 porciones', 44900.00), ('Torta Tres Leches', '25 porciones', 66900.00),
        ('Torta Pompadour', '10 porciones', 40900.00), ('Torta Pompadour', '15 porciones', 51900.00), ('Torta Pompadour', '25 porciones', 74900.00),
        ('Torta Sacher', '6 porciones', 29900.00), ('Torta Sacher', '10 porciones', 43900.00), ('Torta Sacher', '16 porciones', 61900.00),
        ('Torta Ópera', '6 porciones', 31900.00), ('Torta Ópera', '10 porciones', 46900.00), ('Torta Ópera', '16 porciones', 65900.00),
        ('Torta Tiramisú', '6 porciones', 28900.00), ('Torta Tiramisú', '10 porciones', 41900.00), ('Torta Tiramisú', '16 porciones', 58900.00),
        ('Pavlova de estación', '6 porciones', 27900.00), ('Pavlova de estación', '8 porciones', 34900.00), ('Pavlova de estación', '12 porciones', 46900.00)
) AS v(product_name, label, price)
JOIN products p ON LOWER(p.name) = LOWER(v.product_name)
ON CONFLICT (product_id, label) DO NOTHING;
