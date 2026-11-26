package com.ticketdesk.common;

import java.util.Arrays;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

@Component
public class CurrentUser {

    public User get() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()
                || !(autenticacion.getPrincipal() instanceof User user)) {
            throw ApiException.unauthorized("Se requiere un token JWT válido");
        }
        return user;
    }

    public void requireRole(User actor, Role... permitidos) {
        List<Role> roles = Arrays.asList(permitidos);
        if (!roles.contains(actor.getRole())) {
            throw ApiException.forbidden("Se requiere uno de estos roles: " + roles);
        }
    }
}
