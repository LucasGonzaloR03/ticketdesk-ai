package com.ticketdesk.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;
import com.ticketdesk.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwt;
    @Mock
    private UserRepository users;

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unTokenValidoAutenticaAlUsuario() throws Exception {
        User agente = usuario(2L, Role.AGENT);
        when(jwt.parse("token")).thenReturn(Optional.of(new JwtClaims(2L, agente.getEmail(), Role.AGENT)));
        when(users.findById(2L)).thenReturn(Optional.of(agente));
        MockHttpServletRequest request = requestConToken("token");
        MockFilterChain cadena = new MockFilterChain();

        new JwtAuthenticationFilter(jwt, users).doFilter(request, new MockHttpServletResponse(), cadena);

        assertEquals(agente, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_AGENT")));
        assertNotNull(cadena.getRequest());
    }

    @Test
    void unTokenInvalidoNoAutenticaYPasaLaCadena() throws Exception {
        when(jwt.parse("malo")).thenReturn(Optional.empty());
        MockFilterChain cadena = new MockFilterChain();

        new JwtAuthenticationFilter(jwt, users).doFilter(requestConToken("malo"),
                new MockHttpServletResponse(), cadena);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
        verify(users, never()).findById(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void sinCabeceraNoIntentaValidarNada() throws Exception {
        MockFilterChain cadena = new MockFilterChain();

        new JwtAuthenticationFilter(jwt, users).doFilter(new MockHttpServletRequest(),
                new MockHttpServletResponse(), cadena);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertNotNull(cadena.getRequest());
        verify(jwt, never()).parse(org.mockito.ArgumentMatchers.anyString());
    }

    private MockHttpServletRequest requestConToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    private User usuario(Long id, Role rol) {
        User user = new User();
        user.setId(id);
        user.setEmail("agente@ticketdesk.dev");
        user.setRole(rol);
        return user;
    }
}
