package com.ticketdesk.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

class GeminiProviderTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void clasificaConGenerateContentYPideJson() throws Exception {
        String json = "{\"categoria\":\"ACCOUNT\",\"prioridad\":\"LOW\",\"motivo\":\"Cambio de email\"}";
        FakeAiHttp http = new FakeAiHttp(respuestaConTexto("```json\n" + json + "\n```"));
        GeminiProvider provider = new GeminiProvider(http);

        AiClassification resultado = provider.classify(
                new Prompt("Clasificá", "contenido"), "gemini-4-hydrogen", "AIza-prueba");

        assertEquals(Category.ACCOUNT, resultado.categoria());
        assertEquals(Priority.LOW, resultado.prioridad());
        assertEquals("Cambio de email", resultado.motivo());
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent",
                http.url);
        assertEquals("AIza-prueba", http.headers.get("x-goog-api-key"));
        JsonNode request = mapper.readTree(http.body);
        assertTrue(request.get("system_instruction").get("parts").get(0).get("text").asText()
                .startsWith("Clasificá"));
        assertEquals("contenido", request.get("contents").get(0).get("parts").get(0).get("text").asText());
        assertEquals("application/json", request.get("generationConfig").get("responseMimeType").asText());
    }

    @Test
    void resumeSinForzarJson() throws Exception {
        FakeAiHttp http = new FakeAiHttp(respuestaConTexto("resumen"));
        GeminiProvider provider = new GeminiProvider(http);

        assertEquals("resumen", provider.summarize(
                new Prompt("Resumí", "contenido"), "gemini-3.5-flash-lite", "AIza-prueba"));
        assertFalse(mapper.readTree(http.body).get("generationConfig").has("responseMimeType"));
    }

    @Test
    void sugiereCamposConJsonDentroDeBloques() throws Exception {
        String json = "{\"title\":\"Cambio de email\",\"description\":\"Quiero actualizar mi correo\","
                + "\"category\":\"ACCOUNT\",\"priority\":\"LOW\"}";
        FakeAiHttp http = new FakeAiHttp(respuestaConTexto("```json\n" + json + "\n```"));
        GeminiProvider provider = new GeminiProvider(http);

        AiFieldSuggestion sugerencia = provider.suggestFields(
                AiPrompts.suggestFields("Quiero actualizar mi correo"), "gemini-4-carbon", "AIza-prueba");

        assertEquals("Cambio de email", sugerencia.titulo());
        assertEquals("Quiero actualizar mi correo", sugerencia.descripcion());
        assertEquals(Category.ACCOUNT, sugerencia.categoria());
        assertEquals(Priority.LOW, sugerencia.prioridad());
        JsonNode request = mapper.readTree(http.body);
        assertEquals("application/json", request.get("generationConfig").get("responseMimeType").asText());
        assertTrue(request.get("system_instruction").get("parts").get(0).get("text").asText()
                .contains("titulo"));
    }

    @Test
    void respuestaSinTextoDaErrorClaro() {
        FakeAiHttp http = new FakeAiHttp("{\"candidates\":[]}");
        GeminiProvider provider = new GeminiProvider(http);

        ApiException error = assertThrows(ApiException.class, () -> provider.suggestReply(
                new Prompt("Redactá", "contenido"), "gemini-4-hydrogen", "AIza-prueba"));

        assertTrue(error.getMessage().contains("no devolvió texto"));
    }

    private String respuestaConTexto(String texto) {
        ObjectNode parte = mapper.createObjectNode().put("text", texto);
        ArrayNode partes = mapper.createArrayNode().add(parte);
        ObjectNode contenido = mapper.createObjectNode().set("parts", partes);
        ObjectNode candidato = mapper.createObjectNode().set("content", contenido);
        return mapper.createObjectNode().set("candidates", mapper.createArrayNode().add(candidato)).toString();
    }
}
