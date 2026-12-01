package com.tienda.contact.controller;

import com.tienda.contact.dto.ContactDtos.ContactRequest;
import com.tienda.contact.dto.ContactDtos.ContactResponse;
import com.tienda.contact.entity.MessageStatus;
import com.tienda.contact.service.ContactService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contact")
@RequiredArgsConstructor
@Tag(name = "Contacto", description = "Formulario público de contacto y bandeja administrativa")
public class ContactController {

    private final ContactService contactService;

    @PostMapping
    @Operation(summary = "Enviar mensaje de contacto", description = "Endpoint público para visitantes")
    public ResponseEntity<ContactResponse> submit(@Valid @RequestBody ContactRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contactService.submit(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Listar mensajes de contacto",
            description = "Soporta filtro opcional por estado (?status=UNREAD|READ|REPLIED)",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<List<ContactResponse>> list(@RequestParam(required = false) MessageStatus status) {
        return ResponseEntity.ok(contactService.findAll(status));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Marcar mensaje como leído", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ContactResponse> markAsRead(@PathVariable Long id) {
        return ResponseEntity.ok(contactService.markAsRead(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar mensaje de contacto", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contactService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
