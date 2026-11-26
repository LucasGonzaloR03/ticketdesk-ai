package com.ticketdesk.embedding;

/** Fila devuelta por la consulta vectorial, ya con su puntaje de similitud. */
public record DuplicateRow(
        long id,
        String titulo,
        String status,
        String priority,
        String category,
        double similarity) {
}
