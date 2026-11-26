package com.ticketdesk.auth.dto;

import com.ticketdesk.user.Role;

public record AuthResponse(
        String token,
        String tokenType,
        Long userId,
        String email,
        Role role,
        String name) {
}
