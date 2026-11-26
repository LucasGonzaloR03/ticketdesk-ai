package com.ticketdesk.embedding.dto;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.TicketStatus;

public record DuplicateResponse(
        Long id,
        String titulo,
        TicketStatus status,
        Priority priority,
        Category category,
        double similitud) {
}
