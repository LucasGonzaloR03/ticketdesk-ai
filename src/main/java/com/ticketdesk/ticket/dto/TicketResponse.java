package com.ticketdesk.ticket.dto;

import java.time.Instant;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.ticket.TicketSource;
import com.ticketdesk.ticket.TicketStatus;

public record TicketResponse(
        Long id,
        String titulo,
        String descripcion,
        TicketStatus status,
        Priority priority,
        Category category,
        Long requesterId,
        String requesterName,
        Long assigneeId,
        String assigneeName,
        String summary,
        Instant createdAt,
        Instant updatedAt,
        TicketSource source) {

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitulo(),
                ticket.getDescripcion(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory(),
                ticket.getRequester().getId(),
                ticket.getRequester().getName(),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getId(),
                ticket.getAssignee() == null ? null : ticket.getAssignee().getName(),
                ticket.getSummary(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getSource());
    }
}
