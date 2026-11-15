package com.tienda.contact.dto;

import com.tienda.contact.entity.MessageStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class ContactDtos {

    private ContactDtos() {
    }

    public record ContactRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
            String name,

            @NotBlank(message = "El email es obligatorio")
            @Email(message = "Formato de email inválido")
            @Size(max = 150, message = "El email no puede superar los 150 caracteres")
            String email,

            @Size(max = 40, message = "El teléfono no puede superar los 40 caracteres")
            String phone,

            @NotBlank(message = "El asunto es obligatorio")
            @Size(max = 200, message = "El asunto no puede superar los 200 caracteres")
            String subject,

            @NotBlank(message = "El mensaje es obligatorio")
            String message
    ) {
    }

    public record ContactResponse(
            Long id,
            String name,
            String email,
            String phone,
            String subject,
            String message,
            MessageStatus status,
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
