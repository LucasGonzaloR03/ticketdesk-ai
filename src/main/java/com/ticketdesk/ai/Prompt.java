package com.ticketdesk.ai;

/**
 * Un prompt siempre tiene dos partes separadas: instrucciones de nuestro sistema
 * y datos del ticket, que son contenido no confiable.
 */
public record Prompt(String instrucciones, String contenido) {
}
