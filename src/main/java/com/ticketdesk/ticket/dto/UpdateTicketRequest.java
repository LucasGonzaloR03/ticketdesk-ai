package com.ticketdesk.ticket.dto;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.TicketStatus;

public record UpdateTicketRequest(
        TicketStatus status,
        Priority priority,
        Category category) {
}
