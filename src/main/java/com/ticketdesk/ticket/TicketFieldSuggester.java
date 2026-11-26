package com.ticketdesk.ticket;

import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
public class TicketFieldSuggester {

    private static final Set<String> FACTURACION = Set.of(
            "factura", "billing", "invoice", "pago", "cobro", "precio", "tarjeta");
    private static final Set<String> CUENTA = Set.of(
            "contraseña", "password", "login", "acceso", "cuenta", "account", "usuario");
    private static final Set<String> TECNICO = Set.of(
            "error", "falla", "no funciona", "sistema", "bug", "pantalla", "conexion");
    private static final Set<String> CRITICO = Set.of("crítico", "critico", "critical");
    private static final Set<String> URGENTE = Set.of("urgente", "urgent", "inmediato", "bloqueado");

    public String titulo(String texto, String fallback) {
        String candidato = texto.lines()
                .map(linea -> linea.replaceFirst("^[-*•\\s]+", "").strip())
                .filter(linea -> linea.length() >= 10)
                .findFirst()
                .orElse(fallback);
        return candidato.length() <= 255 ? candidato : candidato.substring(0, 255);
    }

    public Priority prioridad(String texto) {
        if (contiene(texto, CRITICO)) {
            return Priority.CRITICAL;
        }
        if (contiene(texto, URGENTE)) {
            return Priority.HIGH;
        }
        return Priority.MEDIUM;
    }

    public Category categoria(String texto) {
        if (contiene(texto, FACTURACION)) {
            return Category.BILLING;
        }
        if (contiene(texto, CUENTA)) {
            return Category.ACCOUNT;
        }
        if (contiene(texto, TECNICO)) {
            return Category.TECHNICAL;
        }
        return Category.OTHER;
    }

    private boolean contiene(String texto, Set<String> palabras) {
        String minusculas = texto.toLowerCase(Locale.ROOT);
        return palabras.stream().anyMatch(palabra -> minusculas.contains(palabra.toLowerCase(Locale.ROOT)));
    }
}
