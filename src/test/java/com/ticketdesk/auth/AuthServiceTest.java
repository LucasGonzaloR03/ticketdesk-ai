package com.ticketdesk.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ticketdesk.auth.dto.AuthResponse;
import com.ticketdesk.auth.dto.LoginRequest;
import com.ticketdesk.auth.dto.RegisterRequest;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;
import com.ticketdesk.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private PasswordEncoder encoder;
    @Mock
    private JwtService jwt;
    @InjectMocks
    private AuthService service;

    @Test
    void registroCreaClienteConPasswordHasheada() {
        when(users.findByEmail("nuevo@ticketdesk.dev")).thenReturn(Optional.empty());
        when(encoder.encode("secreto123")).thenReturn("HASH");
        when(users.save(any(User.class))).thenAnswer(invocacion -> {
            User guardado = invocacion.getArgument(0);
            guardado.setId(9L);
            return guardado;
        });
        when(jwt.generate(any(User.class))).thenReturn("TOKEN");

        AuthResponse respuesta = service.register(
                new RegisterRequest("NUEVO@ticketdesk.dev", "secreto123", "Nuevo Cliente"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertEquals(Role.CLIENT, captor.getValue().getRole());
        assertEquals("HASH", captor.getValue().getPasswordHash());
        assertEquals("nuevo@ticketdesk.dev", captor.getValue().getEmail());
        assertEquals(Role.CLIENT, respuesta.role());
        assertEquals("TOKEN", respuesta.token());
    }

    @Test
    void registroRechazaEmailDuplicado() {
        when(users.findByEmail("cliente@ticketdesk.dev")).thenReturn(Optional.of(new User()));

        assertThrows(ApiException.class, () -> service.register(
                new RegisterRequest("cliente@ticketdesk.dev", "secreto123", "Otro")));
        verify(users, never()).save(any());
    }

    @Test
    void loginDevuelveTokenConCredencialesValidas() {
        User user = usuario("agente@ticketdesk.dev", "HASH", Role.AGENT);
        when(users.findByEmail("agente@ticketdesk.dev")).thenReturn(Optional.of(user));
        when(encoder.matches("demo1234", "HASH")).thenReturn(true);
        when(jwt.generate(user)).thenReturn("TOKEN");

        AuthResponse respuesta = service.login(new LoginRequest("agente@ticketdesk.dev", "demo1234"));

        assertEquals(Role.AGENT, respuesta.role());
        assertEquals("TOKEN", respuesta.token());
    }

    @Test
    void loginRechazaPasswordIncorrecta() {
        when(users.findByEmail("cliente@ticketdesk.dev"))
                .thenReturn(Optional.of(usuario("cliente@ticketdesk.dev", "HASH", Role.CLIENT)));
        when(encoder.matches("mala", "HASH")).thenReturn(false);

        assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("cliente@ticketdesk.dev", "mala")));
        verify(jwt, never()).generate(any());
    }

    @Test
    void loginRechazaEmailDesconocido() {
        when(users.findByEmail("nadie@ticketdesk.dev")).thenReturn(Optional.empty());

        assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("nadie@ticketdesk.dev", "demo1234")));
    }

    private User usuario(String email, String hash, Role rol) {
        User user = new User();
        user.setId(2L);
        user.setEmail(email);
        user.setPasswordHash(hash);
        user.setRole(rol);
        return user;
    }
}
