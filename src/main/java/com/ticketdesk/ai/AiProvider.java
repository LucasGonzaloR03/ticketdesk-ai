package com.ticketdesk.ai;

/**
 * Toda la IA pasa por acá. Cambiar de proveedor no requiere tocar AiService,
 * y en los tests se reemplaza por un mock que no llama a internet.
 * La apiKey viaja en memoria; el MockProvider la ignora.
 * El modelo elegido en Config. IA llega a los proveedores reales.
 */
public interface AiProvider {

    String nombre();

    AiClassification classify(Prompt prompt, String modelo, String apiKey);

    String summarize(Prompt prompt, String modelo, String apiKey);

    String suggestReply(Prompt prompt, String modelo, String apiKey);

    /** Sugiere campos para un preview de importación, sin persistir nada. */
    AiFieldSuggestion suggestFields(Prompt prompt, String modelo, String apiKey);
}
