package com.ticketdesk.user.dto;

import java.time.Instant;

public record AiSettingsResponse(
        String provider,
        String model,
        String keyHint,
        Instant updatedAt) {
}
