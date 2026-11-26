package com.ticketdesk.ai;

import java.util.Locale;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

/**
 * Lógica compartida por los proveedores HTTP: pide JSON al clasificar, parsea
 * la respuesta y deja a cada proveedor sólo su formato de request/response.
 */
abstract class HttpAiProvider implements AiProvider {

    private static final String FORMATO_JSON =
            "\nRespondé únicamente con un objeto JSON con las claves categoria, prioridad y motivo. "
            + "categoria debe ser BILLING, TECHNICAL, ACCOUNT u OTHER; "
            + "prioridad debe ser LOW, MEDIUM, HIGH o CRITICAL; motivo es un texto breve. "
            + "No escribas markdown ni texto adicional.";

    protected final AiHttp http;
    protected final ObjectMapper mapper = new ObjectMapper();

    protected HttpAiProvider(AiHttp http) {
        this.http = http;
    }

    protected abstract String url(String modelo);

    protected abstract Map<String, String> headers(String apiKey);

    protected abstract String body(Prompt prompt, String modelo, boolean jsonMode);

    protected abstract String extraerTexto(String respuesta);

    @Override
    public AiClassification classify(Prompt prompt, String modelo, String apiKey) {
        Prompt conFormato = new Prompt(prompt.instrucciones() + FORMATO_JSON, prompt.contenido());
        return parsearClasificacion(llamar(conFormato, modelo, apiKey, true));
    }

    @Override
    public String summarize(Prompt prompt, String modelo, String apiKey) {
        return llamar(prompt, modelo, apiKey, false);
    }

    @Override
    public String suggestReply(Prompt prompt, String modelo, String apiKey) {
        return llamar(prompt, modelo, apiKey, false);
    }

    protected String llamar(Prompt prompt, String modelo, String apiKey, boolean jsonMode) {
        String respuesta = http.postJson(url(modelo), headers(apiKey), body(prompt, modelo, jsonMode));
        return extraerTexto(respuesta);
    }

    protected JsonNode arbol(String texto) {
        try {
            return mapper.readTree(texto);
        } catch (JsonProcessingException error) {
            throw ApiException.badRequest("El proveedor " + nombre() + " devolvió una respuesta inválida.");
        }
    }

    protected String json(JsonNode nodo) {
        try {
            return mapper.writeValueAsString(nodo);
        } catch (JsonProcessingException error) {
            throw ApiException.badRequest("No se pudo armar el request a " + nombre() + ".");
        }
    }

    private AiClassification parsearClasificacion(String texto) {
        String limpio = texto.trim()
                .replaceFirst("^```(?:json)?", "")
                .replaceFirst("```$", "")
                .trim();
        JsonNode nodo = arbol(limpio);
        String categoriaTexto = valor(nodo, "categoria", "category");
        String prioridadTexto = valor(nodo, "prioridad", "priority");
        String motivo = valor(nodo, "motivo", "reason");
        return new AiClassification(
                enumO(Category.class, categoriaTexto, Category.OTHER),
                enumO(Priority.class, prioridadTexto, Priority.MEDIUM),
                motivo.isEmpty() ? "Clasificación generada por " + nombre() : motivo);
    }

    private static String valor(JsonNode nodo, String... nombres) {
        for (String nombre : nombres) {
            JsonNode valor = nodo.get(nombre);
            if (valor != null && !valor.isNull()) {
                return valor.asText().trim();
            }
        }
        return "";
    }

    private static <E extends Enum<E>> E enumO(Class<E> tipo, String texto, E defecto) {
        try {
            return Enum.valueOf(tipo, texto.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException error) {
            return defecto;
        }
    }
}
