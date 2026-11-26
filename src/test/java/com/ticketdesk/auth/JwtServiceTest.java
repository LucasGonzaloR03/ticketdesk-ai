package com.ticketdesk.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

class JwtServiceTest {

    private static final String SECRETO = Base64.getEncoder()
            .encodeToString("01234567890123456789012345678901".getBytes(StandardCharsets.UTF_8));

    private final JwtService jwt = new JwtService(SECRETO, 60);

    @Test
    void generaUnTokenConLasClaimsEsperadas() {
        JwtClaims claims = jwt.parse(jwt.generate(usuario(7L, "agente@ticketdesk.dev", Role.AGENT))).orElseThrow();

        assertEquals(7L, claims.userId());
        assertEquals("agente@ticketdesk.dev", claims.email());
        assertEquals(Role.AGENT, claims.role());
    }

    @Test
    void rechazaUnTokenManipulado() {
        String token = jwt.generate(usuario(1L, "cliente@ticketdesk.dev", Role.CLIENT));
        int punto = token.lastIndexOf('.');
        char original = token.charAt(punto + 1);
        String manipulado = token.substring(0, punto + 1) + (original == 'A' ? 'B' : 'A') + token.substring(punto + 2);

        assertTrue(jwt.parse(manipulado).isEmpty());
    }

    @Test
    void rechazaUnTokenFirmadoConOtroSecreto() {
        String ajeno = new JwtService(Base64.getEncoder()
                .encodeToString("abcdefghijklmnopqrstuvwxyz123456".getBytes(StandardCharsets.UTF_8)), 60)
                .generate(usuario(1L, "cliente@ticketdesk.dev", Role.CLIENT));

        assertTrue(jwt.parse(ajeno).isEmpty());
    }

    @Test
    void rechazaUnTokenVencido() {
        JwtService vencido = new JwtService(SECRETO, -1);

        assertTrue(vencido.parse(vencido.generate(usuario(1L, "cliente@ticketdesk.dev", Role.CLIENT))).isEmpty());
    }

    private User usuario(Long id, String email, Role rol) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(rol);
        return user;
    }
}
