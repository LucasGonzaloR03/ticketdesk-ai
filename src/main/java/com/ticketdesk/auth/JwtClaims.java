package com.ticketdesk.auth;

import com.ticketdesk.user.Role;

public record JwtClaims(Long userId, String email, Role role) {
}
