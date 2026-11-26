package com.ticketdesk.ai;

/**
 * Toda la IA pasa por acá. Cambiar de proveedor no requiere tocar AiService,
 * y en los tests se reemplaza por un mock que no llama a internet.
 * La apiKey viaja en memoria; el MockProvider la ignora.
 */
public interface AiProvider {

    String nombre();

    AiClassification classify(Prompt prompt, String apiKey);

    String summarize(Prompt prompt, String apiKey);

    String suggestReply(Prompt prompt, String apiKey);
}
