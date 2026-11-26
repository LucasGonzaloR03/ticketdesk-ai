package com.ticketdesk.ai;

import java.time.Duration;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.ticketdesk.common.ApiException;

/**
 * Implementación real de AiHttp con RestClient. Nunca loguea request ni
 * response: la api key viaja sólo en la cabecera de esa llamada.
 */
@Component
public class RestClientAiHttp implements AiHttp {

    private final RestClient client;

    public RestClientAiHttp() {
        this(builderConTimeouts());
    }

    /** Constructor de paquete para poder testear con MockRestServiceServer. */
    RestClientAiHttp(RestClient.Builder builder) {
        this.client = builder.build();
    }

    @Override
    public String postJson(String url, Map<String, String> headers, String body) {
        try {
            String respuesta = client.post()
                    .uri(url)
                    .headers(peticion -> headers.forEach(peticion::set))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return respuesta == null ? "" : respuesta;
        } catch (RestClientResponseException error) {
            // El mensaje del proveedor puede contener datos sensibles: sólo
            // informamos el estado, sin cuerpo ni cabeceras.
            throw ApiException.badRequest("El proveedor de IA devolvió HTTP "
                    + error.getStatusCode().value() + ". Revisá la api key y el modelo elegido.");
        } catch (RestClientException error) {
            throw ApiException.badRequest("No se pudo contactar al proveedor de IA. Intentá de nuevo.");
        }
    }

    private static RestClient.Builder builderConTimeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));
        return RestClient.builder().requestFactory(factory);
    }
}
