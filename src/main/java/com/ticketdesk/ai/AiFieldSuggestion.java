package com.ticketdesk.ai;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

/**
 * Campos sugeridos por la IA para un ticket importado. Es una sugerencia: el
 * usuario la revisa y edita antes de que se cree el ticket.
 */
public record AiFieldSuggestion(
        String titulo,
        String descripcion,
        Category categoria,
        Priority prioridad,
        String motivo) {
}
