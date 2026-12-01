-- Pedidos (cabecera) y su detalle. El pago se realiza con Transbank Webpay Plus.
CREATE TABLE IF NOT EXISTS orders (
    id BIGSERIAL PRIMARY KEY,
    buy_order VARCHAR(26) NOT NULL UNIQUE,
    user_email VARCHAR(150) NOT NULL,
    customer_name VARCHAR(150) NOT NULL,
    delivery_type VARCHAR(20) NOT NULL,
    delivery_address VARCHAR(255),
    notes TEXT,
    subtotal NUMERIC(12, 2) NOT NULL,
    delivery_fee NUMERIC(12, 2) NOT NULL,
    total NUMERIC(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    tbk_token VARCHAR(100) UNIQUE,
    authorization_code VARCHAR(20),
    card_last_digits VARCHAR(4),
    payment_response_code INTEGER,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT chk_orders_status CHECK (status IN ('PENDING_PAYMENT', 'PAID', 'REJECTED', 'CANCELLED')),
    CONSTRAINT chk_orders_delivery CHECK (delivery_type IN ('RETIRO', 'DESPACHO'))
);

CREATE INDEX IF NOT EXISTS idx_orders_user_email ON orders (user_email);

CREATE TABLE IF NOT EXISTS order_items (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(180) NOT NULL,
    size_label VARCHAR(60),
    option_label VARCHAR(150),
    unit_price NUMERIC(12, 2) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    line_total NUMERIC(12, 2) NOT NULL
);
