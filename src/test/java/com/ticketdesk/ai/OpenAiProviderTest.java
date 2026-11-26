package com.ticketdesk.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

class OpenAiProviderTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void clasificaConJsonObjectYParseaCategoriaYPrioridad() throws Exception {
        String json = "{\"categoria\":\"BILLING\",\"prioridad\":\"HIGH\",\"motivo\":\"Cobro duplicado\"}";
        FakeAiHttp http = new FakeAiHttp(mapper.createObjectNode().put("output_text", json).toString());
        OpenAiProvider provider = new OpenAiProvider(http);

        AiClassification resultado = provider.classify(
                new Prompt("Clasificá", "contenido"), "gpt-6-luna", "sk-prueba");

        assertEquals(Category.BILLING, resultado.categoria());
        assertEquals(Priority.HIGH, resultado.prioridad());
        assertEquals("Cobro duplicado", resultado.motivo());
        assertEquals("https://api.openai.com/v1/responses", http.url);
        assertEquals("Bearer sk-prueba", http.headers.get("Authorization"));
        JsonNode request = mapper.readTree(http.body);
        assertEquals("gpt-6-luna", request.get("model").asText());
        assertEquals("json_object", request.get("text").get("format").get("type").asText());
        assertTrue(request.get("instructions").asText().contains("objeto JSON"));
    }

    @Test
    void resumeDesdeElArrayOutputCuandoNoHayOutputText() throws Exception {
        FakeAiHttp http = new FakeAiHttp(
                "{\"output\":[{\"content\":[{\"type\":\"output_text\",\"text\":\"resumen\"}]}]}");
        OpenAiProvider provider = new OpenAiProvider(http);

        assertEquals("resumen", provider.summarize(
                new Prompt("Resumí", "contenido"), "gpt-6-luna", "sk-prueba"));
        JsonNode request = mapper.readTree(http.body);
        assertFalse(request.has("text"));
        assertEquals("Resumí", request.get("instructions").asText());
    }

    @Test
    void respuestaSinTextoDaErrorClaro() {
        FakeAiHttp http = new FakeAiHttp("{\"output\":[]}");
        OpenAiProvider provider = new OpenAiProvider(http);

        ApiException error = assertThrows(ApiException.class, () -> provider.summarize(
                new Prompt("Resumí", "contenido"), "gpt-6-luna", "sk-prueba"));

        assertTrue(error.getMessage().contains("no devolvió texto"));
    }
}
