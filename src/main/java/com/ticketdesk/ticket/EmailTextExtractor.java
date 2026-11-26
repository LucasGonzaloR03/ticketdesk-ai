package com.ticketdesk.ticket;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Collectors;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.ticketdesk.common.ApiException;

import jakarta.mail.Address;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

@Component
public class EmailTextExtractor {

    public static final int MAX_CARACTERES = 20_000;

    private static final byte[] FIRMA_MSG = new byte[] { (byte) 0xD0, (byte) 0xCF, (byte) 0x11, (byte) 0xE0 };
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public Correo extraer(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw ApiException.badRequest("No se recibió ningún archivo .eml");
        }

        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("No se pudo leer el archivo .eml");
        }

        if (empiezaCon(bytes, FIRMA_MSG)) {
            throw ApiException.badRequest("Los archivos .msg de Outlook no están soportados. Exportá el correo a .eml.");
        }
        if (!pareceCorreo(bytes)) {
            throw ApiException.badRequest("El archivo no es un correo .eml válido");
        }

        try {
            MimeMessage mensaje = new MimeMessage(
                    Session.getInstance(new Properties()), new ByteArrayInputStream(bytes));
            Cuerpo cuerpo = leerCuerpo(mensaje);
            String texto = normalizar(cuerpo.combinar());
            if (texto.isBlank()) {
                throw ApiException.badRequest("No se pudo extraer texto del correo");
            }
            boolean recortado = texto.length() > MAX_CARACTERES;
            String resultado = recortado ? texto.substring(0, MAX_CARACTERES) : texto;
            return new Correo(
                    limpiar(mensaje.getSubject()),
                    remitente(mensaje),
                    fecha(mensaje),
                    resultado,
                    cuerpo.adjuntos(),
                    recortado);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw ApiException.badRequest("No se pudo procesar el correo .eml. ¿Está dañado?");
        }
    }

    private Cuerpo leerCuerpo(Part parte) throws Exception {
        List<String> planos = new ArrayList<>();
        List<String> htmls = new ArrayList<>();
        int[] adjuntos = { 0 };
        recorrer(parte, planos, htmls, adjuntos);
        return new Cuerpo(planos, htmls, adjuntos[0]);
    }

    private void recorrer(Part parte, List<String> planos, List<String> htmls, int[] adjuntos) throws Exception {
        if (Part.ATTACHMENT.equalsIgnoreCase(parte.getDisposition())) {
            adjuntos[0]++;
            return;
        }

        Object contenido = parte.getContent();
        if (contenido instanceof MimeMultipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                recorrer(multipart.getBodyPart(i), planos, htmls, adjuntos);
            }
            return;
        }

        if (contenido instanceof String texto) {
            if (parte.isMimeType("text/html")) {
                htmls.add(Jsoup.parse(texto).text());
            } else {
                planos.add(texto);
            }
        }
    }

    private String remitente(MimeMessage mensaje) {
        try {
            Address[] direcciones = mensaje.getFrom();
            if (direcciones == null || direcciones.length == 0) {
                return null;
            }
            return limitar(direcciones[0].toString(), 255);
        } catch (Exception e) {
            return null;
        }
    }

    private String fecha(MimeMessage mensaje) {
        try {
            var enviado = mensaje.getSentDate();
            return enviado == null ? null : FECHA.format(enviado.toInstant().atOffset(ZoneOffset.UTC));
        } catch (Exception e) {
            return null;
        }
    }

    private String limpiar(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.replace('\r', ' ').replace('\n', ' ').strip();
        if (limpio.isEmpty()) {
            return null;
        }
        return limitar(limpio, 255);
    }

    private String limitar(String valor, int max) {
        return valor.length() <= max ? valor : valor.substring(0, max);
    }

    private boolean pareceCorreo(byte[] bytes) {
        String inicio = new String(bytes, 0, Math.min(bytes.length, 8192), StandardCharsets.ISO_8859_1)
                .toLowerCase(Locale.ROOT);
        return inicio.contains("subject:") || inicio.contains("mime-version:")
                || inicio.contains("from:") || inicio.contains("date:")
                || inicio.contains("received:");
    }

    private boolean empiezaCon(byte[] bytes, byte[] firma) {
        if (bytes.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if (bytes[i] != firma[i]) {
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

    public record Cuerpo(List<String> planos, List<String> htmls, int adjuntos) {
        String combinar() {
            List<String> elegidos = planos.isEmpty() ? htmls : planos;
            return String.join("\n", elegidos);
        }
    }

    public record Correo(String asunto, String remitente, String fecha, String texto,
            int adjuntos, boolean recortado) {
    }
}
