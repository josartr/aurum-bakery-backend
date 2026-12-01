package com.tienda.catalog.order;

/**
 * Ciclo de vida de un pedido:
 * PENDING_PAYMENT → (Webpay aprueba) PAID
 *                 → (Webpay rechaza) REJECTED
 *                 → (usuario anula en Webpay) CANCELLED
 */
public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    REJECTED,
    CANCELLED
}
