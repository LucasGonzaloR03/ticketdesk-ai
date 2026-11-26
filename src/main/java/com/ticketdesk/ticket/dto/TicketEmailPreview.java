package com.ticketdesk.ticket.dto;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

public record TicketEmailPreview(
        String titulo,
        String descripcion,
        Priority priority,
        Category category,
        String remitente,
        String fecha,
        String nombreArchivo,
        int caracteres,
        int adjuntos,
        boolean recortado,
        String provider) {
}
