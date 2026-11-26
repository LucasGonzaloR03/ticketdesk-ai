package com.ticketdesk.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.ticketdesk.common.ApiException;

class RestClientAiHttpTest {

    private static final String URL = "https://api.openai.com/v1/responses";

    @Test
    void postJsonMandaLaCabeceraYDevuelveElCuerpo() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer sk-prueba"))
                .andExpect(content().json("{\"model\":\"gpt-6-luna\"}"))
                .andRespond(withSuccess("{\"output_text\":\"hola\"}", MediaType.APPLICATION_JSON));
        RestClientAiHttp http = new RestClientAiHttp(builder);

        assertEquals("{\"output_text\":\"hola\"}", http.postJson(URL,
                Map.of("Authorization", "Bearer sk-prueba"), "{\"model\":\"gpt-6-luna\"}"));
        server.verify();
    }

    @Test
    void errorDelProveedorNoFiltraLaClave() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(URL)).andRespond(
                withStatus(HttpStatus.UNAUTHORIZED).body("sk-prueba rechazada"));
        RestClientAiHttp http = new RestClientAiHttp(builder);

        ApiException error = assertThrows(ApiException.class, () -> http.postJson(URL,
                Map.of("Authorization", "Bearer sk-prueba"), "{}"));

        assertEquals("El proveedor de IA devolvió HTTP 401. Revisá la api key y el modelo elegido.",
                error.getMessage());
        assertFalse(error.getMessage().contains("sk-prueba"));
        server.verify();
    }
}
