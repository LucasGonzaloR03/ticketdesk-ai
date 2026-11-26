package com.ticketdesk.ai;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ticketdesk.common.ApiException;

/**
 * Proveedor real de Anthropic usando la API Messages. La clave viaja en
 * x-api-key y el modelo elegido en el cuerpo.
 */
@Component
public class AnthropicProvider extends HttpAiProvider {

    public static final String NOMBRE = "ANTHROPIC";
    private static final String URL = "https://api.anthropic.com/v1/messages";
    private static final String VERSION = "2023-06-01";
    private static final int MAX_TOKENS = 512;

    public AnthropicProvider(AiHttp http) {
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
        return Map.of("x-api-key", apiKey, "anthropic-version", VERSION);
    }

    @Override
    protected String body(Prompt prompt, String modelo, boolean jsonMode) {
        ObjectNode nodo = mapper.createObjectNode();
        nodo.put("model", modelo);
        nodo.put("max_tokens", MAX_TOKENS);
        nodo.put("system", prompt.instrucciones());
        ArrayNode mensajes = nodo.putArray("messages");
        ObjectNode mensaje = mensajes.addObject();
        mensaje.put("role", "user");
        mensaje.put("content", prompt.contenido());
        return json(nodo);
    }

    @Override
    protected String extraerTexto(String respuesta) {
        JsonNode root = arbol(respuesta);
        StringBuilder texto = new StringBuilder();
        root.path("content").forEach(bloque -> {
            if ("text".equals(bloque.path("type").asText())) {
                texto.append(bloque.path("text").asText());
            }
        });
        if (texto.length() == 0) {
            throw ApiException.badRequest("Anthropic no devolvió texto utilizable.");
        }
        return texto.toString();
    }
}
