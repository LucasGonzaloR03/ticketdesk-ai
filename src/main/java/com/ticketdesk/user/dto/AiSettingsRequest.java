package com.ticketdesk.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiSettingsRequest(
        @NotBlank @Size(max = 100) String provider,
        @Size(max = 100) String model,
        @NotBlank @Size(max = 512) String apiKey) {
}
