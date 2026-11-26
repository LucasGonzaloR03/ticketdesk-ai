package com.ticketdesk.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.ticketdesk.common.ApiException;
import com.ticketdesk.ticket.PdfTextExtractor.Extracto;

class PdfTextExtractorTest {

    private final PdfTextExtractor extractor = new PdfTextExtractor();

    @Test
    void extraeTextoYNumeroDePaginas() throws IOException {
        MockMultipartFile archivo = archivo("reporte.pdf", pdfConTexto("Factura urgente del cliente"));

        Extracto extraido = extractor.extraer(archivo);

        assertTrue(extraido.texto().contains("Factura urgente del cliente"));
        assertEquals(1, extraido.paginas());
        assertFalse(extraido.recortado());
    }

    @Test
    void rechazaUnArchivoQueNoEsPdf() {
        MockMultipartFile archivo = archivo("reporte.txt", "hola".getBytes(StandardCharsets.UTF_8));

        ApiException error = assertThrows(ApiException.class, () -> extractor.extraer(archivo));

        assertEquals(400, error.getStatus().value());
        assertEquals("El archivo no es un PDF válido", error.getMessage());
    }

    @Test
    void rechazaUnPdfSinTextoPorSerPosiblementeEscaneado() throws IOException {
        MockMultipartFile archivo = archivo("escaneado.pdf", pdfVacio());

        ApiException error = assertThrows(ApiException.class, () -> extractor.extraer(archivo));

        assertTrue(error.getMessage().contains("escaneado"));
    }

    @Test
    void rechazaUnArchivoVacio() {
        MockMultipartFile archivo = archivo("vacio.pdf", new byte[0]);

        assertThrows(ApiException.class, () -> extractor.extraer(archivo));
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

    private byte[] pdfVacio() throws IOException {
        try (PDDocument documento = new PDDocument()) {
            documento.addPage(new PDPage());
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            documento.save(salida);
            return salida.toByteArray();
        }
    }
}
