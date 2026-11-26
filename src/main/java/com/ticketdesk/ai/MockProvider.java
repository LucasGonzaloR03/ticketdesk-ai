package com.ticketdesk.ai;

import org.springframework.stereotype.Component;

import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

/**
 * Respuestas fijas para que Swagger y los tests funcionen sin API key ni red.
 */
@Component
public class MockProvider implements AiProvider {

    public static final String NOMBRE = "MOCK";

    @Override
    public String nombre() {
        return NOMBRE;
    }

    @Override
    public AiClassification classify(Prompt prompt, String modelo, String apiKey) {
        return new AiClassification(Category.TECHNICAL, Priority.MEDIUM,
                "Clasificación de ejemplo generada por MockProvider");
    }

    @Override
    public String summarize(Prompt prompt, String modelo, String apiKey) {
        return "Resumen de ejemplo: el cliente reporta un problema y el equipo está revisando el ticket. "
                + "Generado por MockProvider.";
    }

    @Override
    public String suggestReply(Prompt prompt, String modelo, String apiKey) {
        return "Hola, gracias por contactarnos. Estamos revisando tu consulta y te respondemos "
                + "a la brevedad. (Borrador generado por MockProvider; revisalo antes de enviarlo.)";
    }

    @Override
    public AiFieldSuggestion suggestFields(Prompt prompt, String modelo, String apiKey) {
        return new AiFieldSuggestion("Ticket de ejemplo", "Contenido de ejemplo para el preview.",
                Category.TECHNICAL, Priority.MEDIUM, "Sugerencia de ejemplo generada por MockProvider");
    }
}
