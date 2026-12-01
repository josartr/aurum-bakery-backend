package com.tienda.catalog.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    /**
     * Lo que envía el carrito. Fíjate que NO trae precios:
     * el backend los busca en la base de datos (el navegador es manipulable).
     */
    public record CheckoutRequest(
            @NotEmpty(message = "El carrito está vacío")
            @Size(max = 50, message = "Máximo 50 líneas por pedido")
            List<@Valid CheckoutItem> items,

            @NotNull(message = "El tipo de entrega es obligatorio")
            DeliveryType deliveryType,

            @NotBlank(message = "El nombre de quien recibe es obligatorio")
            @Size(max = 150)
            String customerName,

            @Size(max = 255)
            String deliveryAddress,

            @Size(max = 1000)
            String notes
    ) {
    }

    public record CheckoutItem(
            @NotNull(message = "productId es obligatorio")
            Long productId,

            @Size(max = 60)
            String sizeLabel,

            @Size(max = 150)
            String option,

            @NotNull(message = "La cantidad es obligatoria")
            @Min(value = 1, message = "La cantidad mínima es 1")
            @Max(value = 99, message = "La cantidad máxima es 99")
            Integer quantity
    ) {
    }

    /** Respuesta del checkout: con token + url el frontend redirige a Webpay. */
    public record CheckoutResponse(
            String buyOrder,
            BigDecimal total,
            String token,
            String url
    ) {
    }

    public record OrderItemResponse(
            Long productId,
            String productName,
            String sizeLabel,
            String option,
            BigDecimal unitPrice,
            Integer quantity,
            BigDecimal lineTotal
    ) {
    }

    public record OrderResponse(
            Long id,
            String buyOrder,
            String userEmail,
            String customerName,
            DeliveryType deliveryType,
            String deliveryAddress,
            String notes,
            BigDecimal subtotal,
            BigDecimal deliveryFee,
            BigDecimal total,
            OrderStatus status,
            String authorizationCode,
            String cardLastDigits,
            OffsetDateTime createdAt,
            OffsetDateTime paidAt,
            List<OrderItemResponse> items
    ) {
    }
}
