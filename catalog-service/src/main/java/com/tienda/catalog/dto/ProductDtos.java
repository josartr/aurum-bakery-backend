package com.tienda.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record ProductRequest(
            @NotBlank(message = "El nombre del producto es obligatorio")
            @Size(max = 180, message = "El nombre no puede superar los 180 caracteres")
            String name,

            String description,

            @NotNull(message = "El precio es obligatorio")
            @DecimalMin(value = "0.0", inclusive = true, message = "El precio no puede ser negativo")
            BigDecimal price,

            @NotNull(message = "El stock es obligatorio")
            @Min(value = 0, message = "El stock no puede ser negativo")
            Integer stock,

            @NotBlank(message = "La categoría es obligatoria")
            @Size(max = 100, message = "La categoría no puede superar los 100 caracteres")
            String category,

            @Size(max = 500, message = "La URL de imagen no puede superar los 500 caracteres")
            String imageUrl,

            Boolean active
    ) {
    }

    public record ProductResponse(
            Long id,
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            String category,
            String imageUrl,
            Boolean active,
            OffsetDateTime createdAt,
            List<SizeResponse> sizes
    ) {
    }

    public record SizeResponse(
            String label,
            BigDecimal price
    ) {
    }

    public record ErrorResponse(
            int status,
            String error,
            String message,
            OffsetDateTime timestamp
    ) {
    }
}
