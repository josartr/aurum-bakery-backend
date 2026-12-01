package com.tienda.catalog.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Error de regla de negocio (ej. stock insuficiente, tamaño inválido).
 * Lleva el código HTTP que debe recibir el cliente.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }
}
