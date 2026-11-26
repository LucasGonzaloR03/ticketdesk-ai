package com.ticketdesk.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

import com.ticketdesk.ticket.EmailTextExtractor.Correo;
import com.ticketdesk.ticket.dto.TicketEmailPreview;

@ExtendWith(MockitoExtension.class)
class TicketEmailImportServiceTest {

    @Mock
    private EmailTextExtractor extractor;

    @Spy
    private TicketFieldSuggester sugerencias = new TicketFieldSuggester();

    @Mock
    private AiImportSuggester ai;

    @InjectMocks
    private TicketEmailImportService service;

    @BeforeEach
    void setUp() {
        when(ai.sugerir(any(), any())).thenAnswer(invocacion -> invocacion.getArgument(1));
    }

    @Test
    void usaElAsuntoComotituloYArmaLaDescripcionConLosDatosDelCorreo() {
        when(extractor.extraer(any())).thenReturn(new Correo(
                "Factura urgente del cliente",
                "cliente@example.com",
                "2025-11-26T10:00:00Z",
                "No puedo iniciar sesion en mi cuenta",
                1,
                false));

        TicketEmailPreview preview = service.preview(archivo());

        assertEquals("Factura urgente del cliente", preview.titulo());
        assertTrue(preview.descripcion().startsWith(
                "De: cliente@example.com\nFecha: 2025-11-26T10:00:00Z\n\n"));
        assertTrue(preview.descripcion().contains("No puedo iniciar sesion en mi cuenta"));
        assertEquals(Category.BILLING, preview.category());
        assertEquals(Priority.HIGH, preview.priority());
        assertEquals(1, preview.adjuntos());
        assertEquals(36, preview.caracteres());
        assertNull(preview.provider());
    }

    @Test
    void usaUnTituloPorDefectoCuandoNoHayAsunto() {
        when(extractor.extraer(any())).thenReturn(new Correo(null, null, null, "x", 0, true));

        TicketEmailPreview preview = service.preview(archivo());

        assertEquals("Ticket importado desde correo", preview.titulo());
        assertEquals("x", preview.descripcion());
        assertEquals(Category.OTHER, preview.category());
        assertEquals(Priority.MEDIUM, preview.priority());
        assertTrue(preview.recortado());
    }

    private MockMultipartFile archivo() {
        return new MockMultipartFile("file", "correo.eml", "message/rfc822",
                "%PDF-".getBytes(StandardCharsets.US_ASCII));
    }
}
