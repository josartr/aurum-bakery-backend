package com.tienda.bff.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class BffDtos {

    private BffDtos() {
    }

    public record ProductItem(
            Long id,
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            String category,
            String imageUrl,
            Boolean active,
            OffsetDateTime createdAt,
            List<SizeItem> sizes
    ) {
    }

    public record SizeItem(
            String label,
            BigDecimal price
    ) {
    }

    public record UserItem(
            Long id,
            String fullName,
            String email,
            String role,
            OffsetDateTime createdAt
    ) {
    }

    public record ContactMessageItem(
            Long id,
            String name,
            String email,
            String phone,
            String subject,
            String message,
            String status,
            OffsetDateTime createdAt
    ) {
    }

    public record CatalogViewResponse(
            List<ProductItem> products,
            List<String> categories,
            int totalProducts
    ) {
    }

    public record AdminDashboardResponse(
            long totalUsers,
            long totalProducts,
            long unreadMessagesCount,
            List<ContactMessageItem> unreadMessages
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
