package com.ticketdesk.ticket.dto;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.TicketStatus;

import jakarta.validation.constraints.Size;

/**
 * Todos los campos son opcionales. Si cambia título o descripción se vuelve a
 * generar el embedding del ticket.
 */
public record UpdateTicketRequest(
        @Size(max = 255) String titulo,
        String descripcion,
        TicketStatus status,
        Priority priority,
        Category category) {
}
