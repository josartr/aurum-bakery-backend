package com.tienda.catalog.payment;

/**
 * Falla al comunicarse con Transbank (red caída, credenciales, token inválido).
 */
public class PaymentException extends RuntimeException {

    public PaymentException(String message, Throwable cause) {
        super(message, cause);
    }
}
