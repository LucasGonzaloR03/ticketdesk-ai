package com.ticketdesk.ai;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ticketdesk.common.ApiException;

/**
 * Proveedor real de Google Gemini usando generateContent. La clave viaja en
 * x-goog-api-key y el modelo elegido va en la URL, como pide la API.
 */
@Component
public class GeminiProvider extends HttpAiProvider {

    public static final String NOMBRE = "GEMINI";
    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String METODO = ":generateContent";
    private static final int MAX_TOKENS = 512;

    public GeminiProvider(AiHttp http) {
        super(http);
    }

    @Override
    public String nombre() {
        return NOMBRE;
    }

    @Override
    protected String url(String modelo) {
        return URL + modelo + METODO;
    }

    @Override
    protected Map<String, String> headers(String apiKey) {
        return Map.of("x-goog-api-key", apiKey);
    }

    @Override
    protected String body(Prompt prompt, String modelo, boolean jsonMode) {
        ObjectNode nodo = mapper.createObjectNode();

        ObjectNode sistema = nodo.putObject("system_instruction");
        ArrayNode partesSistema = sistema.putArray("parts");
        partesSistema.addObject().put("text", prompt.instrucciones());

        ArrayNode contents = nodo.putArray("contents");
        ObjectNode mensaje = contents.addObject();
        mensaje.put("role", "user");
        ArrayNode partes = mensaje.putArray("parts");
        partes.addObject().put("text", prompt.contenido());

        ObjectNode configuracion = nodo.putObject("generationConfig");
        configuracion.put("maxOutputTokens", MAX_TOKENS);
        if (jsonMode) {
            configuracion.put("responseMimeType", "application/json");
        }
        return json(nodo);
    }

    @Override
    protected String extraerTexto(String respuesta) {
        JsonNode root = arbol(respuesta);
        StringBuilder texto = new StringBuilder();
        root.path("candidates").forEach(candidato -> candidato.path("content").path("parts")
                .forEach(parte -> texto.append(parte.path("text").asText())));
        if (texto.length() == 0) {
            throw ApiException.badRequest("Gemini no devolvió texto utilizable.");
        }
        return texto.toString();
    }
}
