package com.ticketdesk.ai;

import java.util.Map;

/**
 * Un único punto de salida HTTP para los proveedores de IA. Los tests lo
 * reemplazan por un fake y nunca abren una conexión real.
 */
public interface AiHttp {

    /** POST JSON y devuelve el cuerpo de respuesta como texto. */
    String postJson(String url, Map<String, String> headers, String body);
}
