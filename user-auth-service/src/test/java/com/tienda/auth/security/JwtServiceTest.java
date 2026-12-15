package com.tienda.auth.security;

import com.tienda.auth.entity.Role;
import com.tienda.auth.entity.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "clave-de-prueba-de-al-menos-32-caracteres-para-hs256";

    private User user() {
        return User.builder().id(5L).email("sofia@aurum.cl").fullName("Sofía").role(Role.ADMIN).build();
    }

    @Test
    void tokenGenerado_contieneEmailRolYUserId() {
        JwtService jwtService = new JwtService(SECRET, 60_000);

        String token = jwtService.generateToken(user());
        Claims claims = jwtService.parseClaims(token);

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(claims.getSubject()).isEqualTo("sofia@aurum.cl");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.get("userId", Long.class)).isEqualTo(5L);
    }

    @Test
    void tokenVencido_noEsValido() {
        JwtService jwtService = new JwtService(SECRET, -1_000); // expira en el pasado

        assertThat(jwtService.isTokenValid(jwtService.generateToken(user()))).isFalse();
    }

    @Test
    void tokenFirmadoConOtraClave_noEsValido() {
        JwtService emisor = new JwtService(SECRET, 60_000);
        JwtService verificador = new JwtService("otra-clave-distinta-de-al-menos-32-caracteres!!", 60_000);

        assertThat(verificador.isTokenValid(emisor.generateToken(user()))).isFalse();
    }

    @Test
    void tokenManipulado_noEsValido() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.generateToken(user());
        int idx = token.lastIndexOf('.') + 5;
        char replacement = token.charAt(idx) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, idx) + replacement + token.substring(idx + 1);

        assertThat(jwtService.isTokenValid(tampered)).isFalse();
    }

    @Test
    void refreshToken_seGeneraYValidaCorrectamente() {
        JwtService jwtService = new JwtService(SECRET, 60_000, 120_000);

        String refreshToken = jwtService.generateRefreshToken(user());
        Claims claims = jwtService.parseClaims(refreshToken);

        assertThat(jwtService.isRefreshTokenValid(refreshToken)).isTrue();
        assertThat(claims.getSubject()).isEqualTo("sofia@aurum.cl");
        assertThat(claims.get("type", String.class)).isEqualTo("refresh");
    }

    @Test
    void accessToken_noEsAceptadoComoRefreshToken() {
        JwtService jwtService = new JwtService(SECRET, 60_000, 120_000);

        String accessToken = jwtService.generateToken(user());

        assertThat(jwtService.isTokenValid(accessToken)).isTrue();
        assertThat(jwtService.isRefreshTokenValid(accessToken)).isFalse();
    }
}
