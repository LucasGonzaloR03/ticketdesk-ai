package com.ticketdesk.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ticketdesk.auth.dto.AuthResponse;
import com.ticketdesk.auth.dto.LoginRequest;
import com.ticketdesk.auth.dto.RegisterRequest;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;
import com.ticketdesk.user.UserRepository;

@Service
@Transactional
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalizar(request.email());
        if (users.findByEmail(email).isPresent()) {
            throw ApiException.badRequest("Ya existe un usuario con ese email");
        }
        User user = new User();
        user.setEmail(email);
        user.setName(request.name().trim());
        user.setPasswordHash(encoder.encode(request.password()));
        user.setRole(Role.CLIENT);
        return respuesta(users.save(user));
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalizar(request.email());
        User user = users.findByEmail(email)
                .orElseThrow(() -> ApiException.unauthorized("Credenciales inválidas"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Credenciales inválidas");
        }
        return respuesta(user);
    }

    private AuthResponse respuesta(User user) {
        return new AuthResponse(jwt.generate(user), "Bearer", user.getId(),
                user.getEmail(), user.getRole(), user.getName());
    }

    private String normalizar(String email) {
        return email.trim().toLowerCase();
    }
}
