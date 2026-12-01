package com.tienda.auth.config;

import com.tienda.auth.entity.Role;
import com.tienda.auth.entity.User;
import com.tienda.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea el usuario vendedor de demostración al arrancar (si no existe).
 * Se hace en Java y no en SQL para que la contraseña pase por el mismo
 * PasswordEncoder (BCrypt) que usa el registro normal.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.seller-email:vendedor@tienda.cl}")
    private String sellerEmail;

    @Value("${app.seed.seller-password:vendedor123}")
    private String sellerPassword;

    @Override
    public void run(String... args) {
        if (userRepository.existsByEmailIgnoreCase(sellerEmail)) {
            return;
        }
        userRepository.save(User.builder()
                .fullName("Vendedor Aurum")
                .email(sellerEmail)
                .password(passwordEncoder.encode(sellerPassword))
                .role(Role.SELLER)
                .build());
        log.info("Usuario vendedor de demostración creado: {}", sellerEmail);
    }
}
