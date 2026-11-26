package com.ticketdesk.ticket;

import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ticketdesk.ticket.PdfTextExtractor.Extracto;
import com.ticketdesk.ticket.dto.TicketImportPreview;

@Service
public class TicketImportService {

    private static final String TITULO_POR_DEFECTO = "Ticket importado desde PDF";

    private static final Set<String> FACTURACION = Set.of(
            "factura", "billing", "invoice", "pago", "cobro", "precio", "tarjeta");
    private static final Set<String> CUENTA = Set.of(
            "contraseña", "password", "login", "acceso", "cuenta", "account", "usuario");
    private static final Set<String> TECNICO = Set.of(
            "error", "falla", "no funciona", "sistema", "bug", "pantalla", "conexion");
    private static final Set<String> CRITICO = Set.of("crítico", "critico", "critical");
    private static final Set<String> URGENTE = Set.of("urgente", "urgent", "inmediato", "bloqueado");

    private final PdfTextExtractor extractor;

    public TicketImportService(PdfTextExtractor extractor) {
        this.extractor = extractor;
    }

    public TicketImportPreview preview(MultipartFile archivo) {
        Extracto extraido = extractor.extraer(archivo);
        String texto = extraido.texto();
        return new TicketImportPreview(
                titulo(texto),
                texto,
                prioridad(texto),
                categoria(texto),
                archivo.getOriginalFilename(),
                extraido.paginas(),
                texto.length(),
                extraido.recortado());
    }

    private String titulo(String texto) {
        String candidato = texto.lines()
                .map(linea -> linea.replaceFirst("^[-*•\\s]+", "").strip())
                .filter(linea -> linea.length() >= 10)
                .findFirst()
                .orElse(TITULO_POR_DEFECTO);
        return candidato.length() <= 255 ? candidato : candidato.substring(0, 255);
    }

    private Priority prioridad(String texto) {
        if (contiene(texto, CRITICO)) {
            return Priority.CRITICAL;
        }
        if (contiene(texto, URGENTE)) {
            return Priority.HIGH;
        }
        return Priority.MEDIUM;
    }

    private Category categoria(String texto) {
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
