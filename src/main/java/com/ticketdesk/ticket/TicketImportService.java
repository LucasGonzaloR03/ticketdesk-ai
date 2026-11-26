package com.ticketdesk.ticket;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ticketdesk.ticket.AiImportSuggester.Campos;
import com.ticketdesk.ticket.PdfTextExtractor.Extracto;
import com.ticketdesk.ticket.dto.TicketImportPreview;

@Service
public class TicketImportService {

    private static final String TITULO_POR_DEFECTO = "Ticket importado desde PDF";

    private final PdfTextExtractor extractor;
    private final TicketFieldSuggester sugerencias;
    private final AiImportSuggester ai;

    public TicketImportService(PdfTextExtractor extractor, TicketFieldSuggester sugerencias,
            AiImportSuggester ai) {
        this.extractor = extractor;
        this.sugerencias = sugerencias;
        this.ai = ai;
    }

    public TicketImportPreview preview(MultipartFile archivo) {
        Extracto extraido = extractor.extraer(archivo);
        String texto = extraido.texto();
        Campos campos = ai.sugerir(texto, new Campos(
                sugerencias.titulo(texto, TITULO_POR_DEFECTO),
                texto,
                sugerencias.prioridad(texto),
                sugerencias.categoria(texto),
                null));
        return new TicketImportPreview(
                campos.titulo(),
                campos.descripcion(),
                campos.priority(),
                campos.category(),
                archivo.getOriginalFilename(),
                extraido.paginas(),
                texto.length(),
                extraido.recortado(),
                campos.provider());
    }
}
