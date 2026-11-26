package com.ticketdesk.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.ticketdesk.ticket.PdfTextExtractor.Extracto;
import com.ticketdesk.ticket.dto.TicketImportPreview;

@ExtendWith(MockitoExtension.class)
class TicketImportServiceTest {

    @Mock
    private PdfTextExtractor extractor;

    @Spy
    private TicketFieldSuggester sugerencias = new TicketFieldSuggester();

    @Mock
    private AiImportSuggester ai;

    @InjectMocks
    private TicketImportService service;

    @BeforeEach
    void setUp() {
        when(ai.sugerir(any(), any())).thenAnswer(invocacion -> invocacion.getArgument(1));
    }

    @Test
    void sugiereTituloCategoriaYPrioridadDesdeElTexto() {
        String texto = "Factura urgente del cliente\nNo puedo iniciar sesion en mi cuenta";
        when(extractor.extraer(any())).thenReturn(new Extracto(texto, 2, false));

        TicketImportPreview preview = service.preview(archivo());

        assertEquals("Factura urgente del cliente", preview.titulo());
        assertEquals(texto, preview.descripcion());
        assertEquals(Category.BILLING, preview.category());
        assertEquals(Priority.HIGH, preview.priority());
        assertEquals(2, preview.paginas());
        assertEquals(texto.length(), preview.caracteres());
        assertFalse(preview.recortado());
        assertNull(preview.provider());
    }

    @Test
    void usaValoresPorDefectoCuandoNoHayPalabrasClave() {
        when(extractor.extraer(any())).thenReturn(new Extracto("x", 1, false));

        TicketImportPreview preview = service.preview(archivo());

        assertEquals("Ticket importado desde PDF", preview.titulo());
        assertEquals(Category.OTHER, preview.category());
        assertEquals(Priority.MEDIUM, preview.priority());
    }

    @Test
    void laPrioridadCriticaGanaSobreLaUrgente() {
        when(extractor.extraer(any()))
                .thenReturn(new Extracto("Fallo crítico y urgente en el sistema", 1, false));

        TicketImportPreview preview = service.preview(archivo());

        assertEquals(Priority.CRITICAL, preview.priority());
        assertEquals(Category.TECHNICAL, preview.category());
    }

    private MockMultipartFile archivo() {
        return new MockMultipartFile("file", "reporte.pdf", "application/pdf",
                "%PDF-".getBytes(StandardCharsets.US_ASCII));
    }
}
