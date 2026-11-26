package com.ticketdesk.ai;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ticketdesk.common.ApiException;

/**
 * Proveedor real de OpenAI usando la API Responses. La clave viaja en la
 * cabecera Authorization y el modelo elegido en el cuerpo.
 */
@Component
public class OpenAiProvider extends HttpAiProvider {

    public static final String NOMBRE = "OPENAI";
    private static final String URL = "https://api.openai.com/v1/responses";
    private static final int MAX_TOKENS = 400;

    public OpenAiProvider(AiHttp http) {
        super(http);
    }

    @Override
    public String nombre() {
        return NOMBRE;
    }

    @Override
    protected String url(String modelo) {
        return URL;
    }

    @Override
    protected Map<String, String> headers(String apiKey) {
        return Map.of("Authorization", "Bearer " + apiKey);
    }

    @Override
    protected String body(Prompt prompt, String modelo, boolean jsonMode) {
        ObjectNode nodo = mapper.createObjectNode();
        nodo.put("model", modelo);
        nodo.put("instructions", prompt.instrucciones());
        nodo.put("input", prompt.contenido());
        nodo.put("max_output_tokens", MAX_TOKENS);
        if (jsonMode) {
            ObjectNode formato = mapper.createObjectNode();
            formato.put("type", "json_object");
            ObjectNode texto = mapper.createObjectNode();
            texto.set("format", formato);
            nodo.set("text", texto);
        }
        return json(nodo);
    }

    @Override
    protected String extraerTexto(String respuesta) {
        JsonNode root = arbol(respuesta);
        JsonNode directo = root.get("output_text");
        if (directo != null && directo.isTextual()) {
            return directo.asText();
        }
        StringBuilder texto = new StringBuilder();
        root.path("output").forEach(item -> item.path("content").forEach(parte -> {
            if ("output_text".equals(parte.path("type").asText())) {
                texto.append(parte.path("text").asText());
            }
        }));
        if (texto.length() == 0) {
            throw ApiException.badRequest("OpenAI no devolvió texto utilizable.");
        }
        return texto.toString();
    }
}
