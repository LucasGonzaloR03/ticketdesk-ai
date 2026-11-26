package com.ticketdesk.ai;

import java.util.Map;

/** AiHttp de prueba: guarda lo que recibió y devuelve una respuesta fija. */
class FakeAiHttp implements AiHttp {

    String url;
    Map<String, String> headers;
    String body;
    private final String respuesta;

    FakeAiHttp(String respuesta) {
        this.respuesta = respuesta;
    }

    @Override
    public String postJson(String url, Map<String, String> headers, String body) {
        this.url = url;
        this.headers = headers;
        this.body = body;
        return respuesta;
    }
}
