package com.ticketdesk.ai.dto;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

public record ClassificationResponse(
        Category categoria,
        Priority prioridad,
        String motivo,
        String provider) {
}
