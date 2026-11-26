package com.ticketdesk.ticket;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ticketdesk.ticket.PdfTextExtractor.Extracto;
import com.ticketdesk.ticket.dto.TicketImportPreview;

@Service
public class TicketImportService {

    private static final String TITULO_POR_DEFECTO = "Ticket importado desde PDF";

    private final PdfTextExtractor extractor;
    private final TicketFieldSuggester sugerencias;

    public TicketImportService(PdfTextExtractor extractor, TicketFieldSuggester sugerencias) {
        this.extractor = extractor;
        this.sugerencias = sugerencias;
    }

    public TicketImportPreview preview(MultipartFile archivo) {
        Extracto extraido = extractor.extraer(archivo);
        String texto = extraido.texto();
        return new TicketImportPreview(
                sugerencias.titulo(texto, TITULO_POR_DEFECTO),
                texto,
                sugerencias.prioridad(texto),
                sugerencias.categoria(texto),
                archivo.getOriginalFilename(),
                extraido.paginas(),
                texto.length(),
                extraido.recortado());
    }
}
