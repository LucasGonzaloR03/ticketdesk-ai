package com.ticketdesk.ticket;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.ticketdesk.common.ApiException;

@Component
public class PdfTextExtractor {

    public static final int MAX_CARACTERES = 20_000;

    private static final byte[] CABECERA_PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    public Extracto extraer(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw ApiException.badRequest("No se recibió ningún archivo PDF");
        }

        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("No se pudo leer el archivo PDF");
        }

        if (!empiezaConPdf(bytes)) {
            throw ApiException.badRequest("El archivo no es un PDF válido");
        }

        try (PDDocument documento = Loader.loadPDF(bytes)) {
            String texto = normalizar(new PDFTextStripper().getText(documento));
            if (texto.isBlank()) {
                throw ApiException.badRequest("No se pudo extraer texto del PDF. ¿Es un archivo escaneado?");
            }
            boolean recortado = texto.length() > MAX_CARACTERES;
            String resultado = recortado ? texto.substring(0, MAX_CARACTERES) : texto;
            return new Extracto(resultado, documento.getNumberOfPages(), recortado);
        } catch (ApiException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw ApiException.badRequest("No se pudo procesar el PDF. ¿Está cifrado o dañado?");
        }
    }

    private boolean empiezaConPdf(byte[] bytes) {
        if (bytes.length < CABECERA_PDF.length) {
            return false;
        }
        for (int i = 0; i < CABECERA_PDF.length; i++) {
            if (bytes[i] != CABECERA_PDF[i]) {
                return false;
            }
        }
        return true;
    }

    private String normalizar(String texto) {
        return texto.replace("\r\n", "\n")
                .replace('\r', '\n')
                .replace('\u00a0', ' ')
                .lines()
                .map(String::strip)
                .filter(linea -> !linea.isBlank())
                .collect(Collectors.joining("\n"));
    }

    public record Extracto(String texto, int paginas, boolean recortado) {
    }
}
