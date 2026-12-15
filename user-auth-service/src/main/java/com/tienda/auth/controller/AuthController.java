package com.tienda.auth.controller;

import com.tienda.auth.dto.AuthDtos.AuthResponse;
import com.tienda.auth.dto.AuthDtos.LoginRequest;
import com.tienda.auth.dto.AuthDtos.RefreshRequest;
import com.tienda.auth.dto.AuthDtos.RegisterRequest;
import com.tienda.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Registro, inicio de sesión y renovación de tokens JWT + HATEOAS")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Registrar nuevo cliente", description = "Crea una cuenta con rol CLIENT y retorna JWT + refreshToken")
    public ResponseEntity<EntityModel<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Valida credenciales y retorna JWT + refreshToken con enlaces HATEOAS")
    public ResponseEntity<EntityModel<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar token JWT", description = "Valida un refresh token vigente y emite un nuevo par de tokens JWT")
    public ResponseEntity<EntityModel<AuthResponse>> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }
}
