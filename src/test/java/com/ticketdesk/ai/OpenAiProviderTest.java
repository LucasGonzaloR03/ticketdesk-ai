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
    void sugiereCamposYValidaLosEnums() throws Exception {
        String json = "{\"titulo\":\"Error al pagar\",\"descripcion\":\"La tarjeta fue rechazada\","
                + "\"categoria\":\"BILLING\",\"prioridad\":\"HIGH\",\"motivo\":\"Pago rechazado\"}";
        FakeAiHttp http = new FakeAiHttp(mapper.createObjectNode().put("output_text", json).toString());
        OpenAiProvider provider = new OpenAiProvider(http);

        AiFieldSuggestion sugerencia = provider.suggestFields(
                AiPrompts.suggestFields("La tarjeta fue rechazada"), "gpt-6-luna", "sk-prueba");

        assertEquals("Error al pagar", sugerencia.titulo());
        assertEquals("La tarjeta fue rechazada", sugerencia.descripcion());
        assertEquals(Category.BILLING, sugerencia.categoria());
        assertEquals(Priority.HIGH, sugerencia.prioridad());
        assertEquals("Pago rechazado", sugerencia.motivo());
        JsonNode request = mapper.readTree(http.body);
        assertEquals("json_object", request.get("text").get("format").get("type").asText());
        assertTrue(request.get("instructions").asText().contains("titulo"));
        assertTrue(request.get("input").asText().contains("<datos_no_confiables>"));
    }

    @Test
    void unaCategoriaInventadaSeRechazaParaQueElImportadorUseHeuristicas() {
        String json = "{\"titulo\":\"Título\",\"descripcion\":\"Descripción\","
                + "\"categoria\":\"MARKETING\",\"prioridad\":\"HIGH\"}";
        FakeAiHttp http = new FakeAiHttp(mapper.createObjectNode().put("output_text", json).toString());
        OpenAiProvider provider = new OpenAiProvider(http);

        ApiException error = assertThrows(ApiException.class, () -> provider.suggestFields(
                AiPrompts.suggestFields("texto"), "gpt-6-luna", "sk-prueba"));

        assertTrue(error.getMessage().contains("Category inválida"));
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
