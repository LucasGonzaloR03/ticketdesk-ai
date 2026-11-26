package com.ticketdesk.embedding;

/**
 * Genera vectores a partir del texto de un ticket. La interfaz permite cambiar
 * el hash local por un modelo real sin tocar el servicio ni el controlador.
 */
public interface EmbeddingProvider {

    String nombre();

    int dimensiones();

    float[] embed(String texto);
}
