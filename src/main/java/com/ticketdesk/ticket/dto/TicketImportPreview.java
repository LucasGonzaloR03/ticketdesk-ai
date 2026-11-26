package com.ticketdesk.ticket.dto;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

public record TicketImportPreview(
        String titulo,
        String descripcion,
        Priority priority,
        Category category,
        String nombreArchivo,
        int paginas,
        int caracteres,
        boolean recortado,
        String provider) {
}
