package com.ticketdesk.ticket.dto;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.TicketSource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(max = 255) String titulo,
        @NotBlank String descripcion,
        Priority priority,
        Category category,
        TicketSource source) {

    public CreateTicketRequest(String titulo, String descripcion, Priority priority, Category category) {
        this(titulo, descripcion, priority, category, null);
    }
}
