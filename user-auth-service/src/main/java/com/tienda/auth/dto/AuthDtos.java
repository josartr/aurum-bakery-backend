package com.tienda.auth.dto;

import com.tienda.auth.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "El nombre completo es obligatorio")
            @Size(min = 2, max = 150, message = "El nombre debe tener entre 2 y 150 caracteres")
            String fullName,

            @NotBlank(message = "El email es obligatorio")
            @Email(message = "Formato de email inválido")
            String email,

            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 6, max = 100, message = "La contraseña debe tener al menos 6 caracteres")
            String password
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "Formato de email inválido")
            String email,

            @NotBlank(message = "La contraseña es obligatoria")
            String password
    ) {
    }

    public record RefreshRequest(
            @NotBlank(message = "El refresh token es obligatorio")
            String refreshToken
    ) {
    }

    public record AuthResponse(
            String token,
            String refreshToken,
            String email,
            Role role,
            String fullName
    ) {
    }

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            Role role,
            OffsetDateTime createdAt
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
