package com.ticketdesk.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;

class AnthropicProviderTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void clasificaConMessagesYParseaCategoriaYPrioridad() throws Exception {
        String json = "{\"category\":\"TECHNICAL\",\"priority\":\"CRITICAL\",\"reason\":\"No entra al sistema\"}";
        com.fasterxml.jackson.databind.node.ArrayNode bloques = mapper.createArrayNode();
        bloques.addObject().put("type", "text").put("text", json);
        FakeAiHttp http = new FakeAiHttp(
                mapper.createObjectNode().set("content", bloques).toString());
        AnthropicProvider provider = new AnthropicProvider(http);

        AiClassification resultado = provider.classify(
                new Prompt("Clasificá", "contenido"), "claude-haiku-5-5", "sk-ant-prueba");

        assertEquals(Category.TECHNICAL, resultado.categoria());
        assertEquals(Priority.CRITICAL, resultado.prioridad());
        assertEquals("No entra al sistema", resultado.motivo());
        assertEquals("https://api.anthropic.com/v1/messages", http.url);
        assertEquals("sk-ant-prueba", http.headers.get("x-api-key"));
        assertEquals("2023-06-01", http.headers.get("anthropic-version"));
        JsonNode request = mapper.readTree(http.body);
        assertEquals("claude-haiku-5-5", request.get("model").asText());
        assertTrue(request.get("system").asText().startsWith("Clasificá"));
        assertEquals("contenido", request.get("messages").get(0).get("content").asText());
    }

    @Test
    void sugiereConcatenandoBloquesDeTexto() throws Exception {
        com.fasterxml.jackson.databind.node.ArrayNode bloques = mapper.createArrayNode();
        bloques.addObject().put("type", "text").put("text", "Hola, ");
        bloques.addObject().put("type", "text").put("text", "te respondemos pronto.");
        FakeAiHttp http = new FakeAiHttp(mapper.createObjectNode().set("content", bloques).toString());
        AnthropicProvider provider = new AnthropicProvider(http);

        assertEquals("Hola, te respondemos pronto.", provider.suggestReply(
                new Prompt("Redactá", "contenido"), "claude-sonnet-5-5", "sk-ant-prueba"));
        assertEquals("claude-sonnet-5-5", mapper.readTree(http.body).get("model").asText());
    }

    @Test
    void sugiereCamposDesdeBloquesDeTexto() throws Exception {
        String json = "{\"titulo\":\"No entra al sistema\",\"descripcion\":\"Error 500 al iniciar\","
                + "\"categoria\":\"TECHNICAL\",\"prioridad\":\"CRITICAL\",\"motivo\":\"Error 500\"}";
        com.fasterxml.jackson.databind.node.ArrayNode bloques = mapper.createArrayNode();
        bloques.addObject().put("type", "text").put("text", json);
        FakeAiHttp http = new FakeAiHttp(
                mapper.createObjectNode().set("content", bloques).toString());
        AnthropicProvider provider = new AnthropicProvider(http);

        AiFieldSuggestion sugerencia = provider.suggestFields(
                AiPrompts.suggestFields("Error 500 al iniciar"), "claude-haiku-5-5", "sk-ant-prueba");

        assertEquals("No entra al sistema", sugerencia.titulo());
        assertEquals(Category.TECHNICAL, sugerencia.categoria());
        assertEquals(Priority.CRITICAL, sugerencia.prioridad());
        assertTrue(mapper.readTree(http.body).get("system").asText().contains("descripcion"));
    }

    @Test
    void unJsonInvalidoSeRechazaParaQueElImportadorUseHeuristicas() {
        com.fasterxml.jackson.databind.node.ArrayNode bloques = mapper.createArrayNode();
        bloques.addObject().put("type", "text").put("text", "esto no es json");
        FakeAiHttp http = new FakeAiHttp(
                mapper.createObjectNode().set("content", bloques).toString());
        AnthropicProvider provider = new AnthropicProvider(http);

        assertThrows(ApiException.class, () -> provider.suggestFields(
                AiPrompts.suggestFields("texto"), "claude-haiku-5-5", "sk-ant-prueba"));
    }

    @Test
    void respuestaSinTextoDaErrorClaro() {
        FakeAiHttp http = new FakeAiHttp("{\"content\":[]}");
        AnthropicProvider provider = new AnthropicProvider(http);

        ApiException error = assertThrows(ApiException.class, () -> provider.summarize(
                new Prompt("Resumí", "contenido"), "claude-haiku-5-5", "sk-ant-prueba"));

        assertTrue(error.getMessage().contains("no devolvió texto"));
    }
}
