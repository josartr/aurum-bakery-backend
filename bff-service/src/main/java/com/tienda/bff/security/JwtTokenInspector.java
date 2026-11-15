package com.tienda.bff.security;

import com.tienda.bff.exception.BffException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtTokenInspector {

    private final SecretKey signingKey;

    public JwtTokenInspector(@Value("${jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public void requireAdmin(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new BffException("Token Bearer requerido", HttpStatus.UNAUTHORIZED);
        }

        String token = authorizationHeader.substring(7);
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            if (claims.getExpiration() == null || claims.getExpiration().before(new Date())) {
                throw new BffException("Token expirado", HttpStatus.UNAUTHORIZED);
            }

            String role = claims.get("role", String.class);
            if (!"ADMIN".equalsIgnoreCase(role)) {
                throw new BffException("Acceso restringido exclusivamente al rol ADMIN", HttpStatus.FORBIDDEN);
            }
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BffException("Token JWT inválido", HttpStatus.UNAUTHORIZED);
        }
    }
}
