package com.ticketdesk.ticket;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ticketdesk.ticket.EmailTextExtractor.Correo;
import com.ticketdesk.ticket.dto.TicketEmailPreview;

@Service
public class TicketEmailImportService {

    private static final String TITULO_POR_DEFECTO = "Ticket importado desde correo";

    private final EmailTextExtractor extractor;
    private final TicketFieldSuggester sugerencias;

    public TicketEmailImportService(EmailTextExtractor extractor, TicketFieldSuggester sugerencias) {
        this.extractor = extractor;
        this.sugerencias = sugerencias;
    }

    public TicketEmailPreview preview(MultipartFile archivo) {
        Correo correo = extractor.extraer(archivo);
        String texto = correo.texto();
        String paraSugerir = correo.asunto() == null ? texto : correo.asunto() + "\n" + texto;
        return new TicketEmailPreview(
                correo.asunto() != null ? correo.asunto() : sugerencias.titulo(texto, TITULO_POR_DEFECTO),
                descripcion(correo),
                sugerencias.prioridad(paraSugerir),
                sugerencias.categoria(paraSugerir),
                correo.remitente(),
                correo.fecha(),
                archivo.getOriginalFilename(),
                texto.length(),
                correo.adjuntos(),
                correo.recortado());
    }

    private String descripcion(Correo correo) {
        StringBuilder resultado = new StringBuilder();
        if (correo.remitente() != null) {
            resultado.append("De: ").append(correo.remitente()).append('\n');
        }
        if (correo.fecha() != null) {
            resultado.append("Fecha: ").append(correo.fecha()).append('\n');
        }
        if (!resultado.isEmpty()) {
            resultado.append('\n');
        }
        return resultado.append(correo.texto()).toString();
    }
}
