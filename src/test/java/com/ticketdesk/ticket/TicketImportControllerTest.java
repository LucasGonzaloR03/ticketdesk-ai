package com.ticketdesk.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.common.GlobalExceptionHandler;

class TicketImportControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AiImportSuggester ai = mock(AiImportSuggester.class);
        when(ai.sugerir(any(), any())).thenAnswer(invocacion -> invocacion.getArgument(1));
        TicketController controller = new TicketController(
                mock(CurrentUser.class),
                mock(TicketService.class),
                new TicketImportService(new PdfTextExtractor(), new TicketFieldSuggester(), ai),
                new TicketEmailImportService(new EmailTextExtractor(), new TicketFieldSuggester(), ai));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void importaUnPdfYDevuelveElPreview() throws Exception {
        mockMvc.perform(multipart("/api/tickets/import").file(
                        archivo("reporte.pdf", pdfConTexto("Factura urgente del cliente"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Factura urgente del cliente"))
                .andExpect(jsonPath("$.category").value("BILLING"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.paginas").value(1));
    }

    @Test
    void importaUnCorreoYDevuelveElPreview() throws Exception {
        String eml = """
                From: Cliente Demo <cliente@example.com>
                Subject: Factura urgente del cliente
                Date: Wed, 26 Nov 2025 10:00:00 +0000
                MIME-Version: 1.0
                Content-Type: text/plain; charset=UTF-8

                No puedo iniciar sesion en mi cuenta.
                """;
        MockMultipartFile correo = new MockMultipartFile(
                "file", "factura.eml", "message/rfc822", eml.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/tickets/import-email").file(correo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Factura urgente del cliente"))
                .andExpect(jsonPath("$.category").value("BILLING"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.remitente", Matchers.containsString("cliente@example.com")));
    }

    @Test
    void rechazaUnArchivoQueNoEsPdf() throws Exception {
        mockMvc.perform(multipart("/api/tickets/import").file(
                        archivo("mal.txt", "hola".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(Matchers.containsString("El archivo no es un PDF válido")));
    }

    @Test
    void elArchivoDemasiadoGrandeDevuelve413() {
        var problem = new GlobalExceptionHandler()
                .handleTooLarge(new MaxUploadSizeExceededException(5 * 1024 * 1024));

        assertEquals(413, problem.getStatus());
    }

    private MockMultipartFile archivo(String nombre, byte[] contenido) {
        return new MockMultipartFile("file", nombre, "application/pdf", contenido);
    }

    private byte[] pdfConTexto(String texto) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            PDPage pagina = new PDPage();
            documento.addPage(pagina);
            try (PDPageContentStream contenido = new PDPageContentStream(documento, pagina)) {
                contenido.beginText();
                contenido.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                contenido.newLineAtOffset(50, 700);
                contenido.showText(texto);
                contenido.endText();
            }
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            documento.save(salida);
            return salida.toByteArray();
        }
    }
}
