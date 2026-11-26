package com.ticketdesk.ticket;

import org.springframework.stereotype.Service;

import com.ticketdesk.ai.AiFieldSuggestion;
import com.ticketdesk.ai.AiPrompts;
import com.ticketdesk.ai.AiProviderResolver;
import com.ticketdesk.ai.AiProviderResolver.Seleccion;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;

/**
 * Sugiere campos para el preview de importación. Sólo llama a la IA cuando el
 * usuario configuró un proveedor real con clave: con MOCK, o si la llamada
 * falla, se quedan las heurísticas de siempre. No persiste nada.
 */
@Service
public class AiImportSuggester {

    /** Campos del preview y nombre del proveedor (null cuando se usó heurística). */
    public record Campos(
            String titulo,
            String descripcion,
            Priority priority,
            Category category,
            String provider) {
    }

    private static final int MAX_TITULO = 255;

    private final AiProviderResolver resolver;
    private final CurrentUser currentUser;

    public AiImportSuggester(AiProviderResolver resolver, CurrentUser currentUser) {
        this.resolver = resolver;
        this.currentUser = currentUser;
    }

    public Campos sugerir(String texto, Campos fallback) {
        try {
            Seleccion seleccion = resolver.resolver(currentUser.get());
            if (seleccion.apiKey() == null) {
                return fallback;
            }

            AiFieldSuggestion sugerencia = seleccion.provider().suggestFields(
                    AiPrompts.suggestFields(texto), seleccion.modelo(), seleccion.apiKey());
            if (sugerencia == null || esBlanco(sugerencia.titulo()) || esBlanco(sugerencia.descripcion())
                    || sugerencia.categoria() == null || sugerencia.prioridad() == null) {
                return fallback;
            }

            return new Campos(
                    recortar(sugerencia.titulo(), MAX_TITULO),
                    sugerencia.descripcion(),
                    sugerencia.prioridad(),
                    sugerencia.categoria(),
                    seleccion.provider().nombre());
        } catch (ApiException | IllegalArgumentException error) {
            return fallback;
        }
    }

    private static boolean esBlanco(String texto) {
        return texto == null || texto.isBlank();
    }

    private static String recortar(String texto, int maximo) {
        String limpio = texto.strip();
        return limpio.length() <= maximo ? limpio : limpio.substring(0, maximo);
    }
}
