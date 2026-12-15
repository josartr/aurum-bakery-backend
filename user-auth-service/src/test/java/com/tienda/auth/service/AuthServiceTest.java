package com.tienda.auth.service;

import com.tienda.auth.dto.AuthDtos.AuthResponse;
import com.tienda.auth.dto.AuthDtos.LoginRequest;
import com.tienda.auth.dto.AuthDtos.RefreshRequest;
import com.tienda.auth.dto.AuthDtos.RegisterRequest;
import com.tienda.auth.entity.Role;
import com.tienda.auth.entity.User;
import com.tienda.auth.exception.BusinessException;
import com.tienda.auth.repository.UserRepository;
import com.tienda.auth.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_creaClienteConPasswordEncriptada() {
        when(userRepository.existsByEmailIgnoreCase("NUEVO@aurum.cl")).thenReturn(false);
        when(passwordEncoder.encode("secreto1")).thenReturn("$2a$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.generateRefreshToken(any(User.class))).thenReturn("refresh-token");

        AuthResponse response = authService.register(
                new RegisterRequest(" Nuevo ", "NUEVO@aurum.cl", "secreto1")).getContent();
        // el servicio debe normalizar: trim del nombre y email en minúsculas

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getRole()).isEqualTo(Role.CLIENT);          // nunca ADMIN desde el registro público
        assertThat(saved.getPassword()).isEqualTo("$2a$hash");       // nunca texto plano
        assertThat(saved.getEmail()).isEqualTo("nuevo@aurum.cl");
        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
    }

    @Test
    void register_emailDuplicado_lanza409() {
        when(userRepository.existsByEmailIgnoreCase("admin@tienda.cl")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("X", "admin@tienda.cl", "123456")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_passwordIncorrecta_lanza401() {
        User user = User.builder().email("admin@tienda.cl").password("$2a$hash").role(Role.ADMIN).build();
        when(userRepository.findByEmailIgnoreCase("admin@tienda.cl")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("mala", "$2a$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin@tienda.cl", "mala")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void refresh_tokenValido_emiteNuevoParDeTokens() {
        User user = User.builder().id(1L).email("cliente@aurum.cl").fullName("Cliente").role(Role.CLIENT).build();
        Claims claims = mock(Claims.class);
        when(jwtService.isRefreshTokenValid("old-refresh")).thenReturn(true);
        when(jwtService.parseClaims("old-refresh")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("cliente@aurum.cl");
        when(userRepository.findByEmailIgnoreCase("cliente@aurum.cl")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("new-access");
        when(jwtService.generateRefreshToken(user)).thenReturn("new-refresh");

        AuthResponse response = authService.refresh(new RefreshRequest("old-refresh")).getContent();

        assertThat(response.token()).isEqualTo("new-access");
        assertThat(response.refreshToken()).isEqualTo("new-refresh");
        assertThat(response.email()).isEqualTo("cliente@aurum.cl");
    }

    @Test
    void refresh_tokenInvalido_lanza401() {
        when(jwtService.isRefreshTokenValid("invalido")).thenReturn(false);

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest("invalido")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
