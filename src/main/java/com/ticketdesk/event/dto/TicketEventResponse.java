package com.ticketdesk.event.dto;

import java.time.Instant;

import com.ticketdesk.event.TicketEvent;

public record TicketEventResponse(
        Long id,
        Long ticketId,
        Long actorId,
        String type,
        String oldValue,
        String newValue,
        Instant createdAt) {

    public static TicketEventResponse from(TicketEvent event) {
        return new TicketEventResponse(
                event.getId(),
                event.getTicket().getId(),
                event.getActor().getId(),
                event.getType(),
                event.getOldValue(),
                event.getNewValue(),
                event.getCreatedAt());
    }
}
