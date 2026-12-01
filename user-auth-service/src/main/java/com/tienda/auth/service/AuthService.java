package com.tienda.auth.service;

import com.tienda.auth.controller.AuthController;
import com.tienda.auth.controller.UserController;
import com.tienda.auth.dto.AuthDtos.AuthResponse;
import com.tienda.auth.dto.AuthDtos.LoginRequest;
import com.tienda.auth.dto.AuthDtos.RegisterRequest;
import com.tienda.auth.entity.Role;
import com.tienda.auth.entity.User;
import com.tienda.auth.exception.BusinessException;
import com.tienda.auth.repository.UserRepository;
import com.tienda.auth.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public EntityModel<AuthResponse> register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("El email ya se encuentra registrado", HttpStatus.CONFLICT);
        }

        User newUser = User.builder()
                .fullName(request.fullName().trim())
                .email(request.email().trim().toLowerCase())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.CLIENT)
                .build();

        User saved = userRepository.save(newUser);
        String token = jwtService.generateToken(saved);
        AuthResponse response = new AuthResponse(token, saved.getEmail(), saved.getRole(), saved.getFullName());

        return toAuthModel(response, true);
    }

    @Transactional(readOnly = true)
    public EntityModel<AuthResponse> login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new BusinessException("Credenciales inválidas", HttpStatus.UNAUTHORIZED));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException("Credenciales inválidas", HttpStatus.UNAUTHORIZED);
        }

        String token = jwtService.generateToken(user);
        AuthResponse response = new AuthResponse(token, user.getEmail(), user.getRole(), user.getFullName());

        return toAuthModel(response, false);
    }

    private EntityModel<AuthResponse> toAuthModel(AuthResponse response, boolean isRegister) {
        EntityModel<AuthResponse> model = EntityModel.of(response);
        if (isRegister) {
            model.add(linkTo(methodOn(AuthController.class).register(null)).withSelfRel());
            model.add(linkTo(methodOn(AuthController.class).login(null)).withRel("login"));
        } else {
            model.add(linkTo(methodOn(AuthController.class).login(null)).withSelfRel());
        }
        model.add(Link.of("/api/v1/products", "catalog"));
        model.add(Link.of("/api/v1/bff/catalog-view", "catalog-view"));
        if (response.role() == Role.SELLER) {
            model.add(Link.of("/api/v1/orders", "orders"));
        }
        if (response.role() == Role.ADMIN) {
            model.add(Link.of("/api/v1/orders", "orders"));
            model.add(linkTo(methodOn(UserController.class).findAll()).withRel("users"));
            model.add(Link.of("/api/v1/bff/admin-dashboard", "admin-dashboard"));
        }
        return model;
    }
}
