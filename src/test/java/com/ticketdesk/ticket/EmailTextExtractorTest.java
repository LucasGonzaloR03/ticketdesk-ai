package com.ticketdesk.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.ticketdesk.common.ApiException;
import com.ticketdesk.ticket.EmailTextExtractor.Correo;

class EmailTextExtractorTest {

    private final EmailTextExtractor extractor = new EmailTextExtractor();

    @Test
    void extraeAsuntoRemitenteFechaYCuerpoDeUnEmlSimple() {
        String eml = """
                From: Cliente Demo <cliente@example.com>
                To: soporte@ticketdesk.dev
                Subject: No puedo iniciar sesion
                Date: Wed, 26 Nov 2025 10:00:00 +0000
                MIME-Version: 1.0
                Content-Type: text/plain; charset=UTF-8

                Hola, no puedo iniciar sesion en mi cuenta. Es urgente.
                """;

        Correo correo = extractor.extraer(archivo("correo.eml", eml));

        assertEquals("No puedo iniciar sesion", correo.asunto());
        assertTrue(correo.remitente().contains("cliente@example.com"));
        assertTrue(correo.fecha().startsWith("2025-11-26T10:00:00"));
        assertTrue(correo.texto().contains("no puedo iniciar sesion en mi cuenta"));
        assertEquals(0, correo.adjuntos());
        assertFalse(correo.recortado());
    }

    @Test
    void convierteElCuerpoHtmlATextoSinScripts() {
        String eml = """
                From: Cliente Demo <cliente@example.com>
                Subject: Factura urgente del cliente
                MIME-Version: 1.0
                Content-Type: text/html; charset=UTF-8

                <html><body><p>Factura urgente del cliente</p><script>noDebeAparecer</script></body></html>
                """;

        Correo correo = extractor.extraer(archivo("factura.eml", eml));

        assertTrue(correo.texto().contains("Factura urgente del cliente"));
        assertFalse(correo.texto().contains("noDebeAparecer"));
    }

    @Test
    void prefiereElTextoPlanoYCuentaLosAdjuntosEnMultipart() {
        String eml = """
                From: Cliente Demo <cliente@example.com>
                Subject: Consulta con adjunto
                MIME-Version: 1.0
                Content-Type: multipart/mixed; boundary="FRONTERA"

                --FRONTERA
                Content-Type: text/plain; charset=UTF-8

                Cuerpo del correo con una consulta urgente.
                --FRONTERA
                Content-Type: application/octet-stream; name="archivo.txt"
                Content-Disposition: attachment; filename="archivo.txt"
                Content-Transfer-Encoding: base64

                aG9sYQ==
                --FRONTERA--
                """;

        Correo correo = extractor.extraer(archivo("adjunto.eml", eml));

        assertTrue(correo.texto().contains("Cuerpo del correo con una consulta urgente"));
        assertEquals(1, correo.adjuntos());
    }

    @Test
    void rechazaUnArchivoMsgDeOutlook() {
        byte[] msg = new byte[] { (byte) 0xD0, (byte) 0xCF, (byte) 0x11, (byte) 0xE0, 0, 0 };

        ApiException error = assertThrows(ApiException.class, () -> extractor.extraer(archivo("correo.msg", msg)));

        assertTrue(error.getMessage().contains(".msg"));
    }

    @Test
    void rechazaUnArchivoQueNoEsCorreo() {
        ApiException error = assertThrows(ApiException.class,
                () -> extractor.extraer(archivo("mal.txt", "hola".getBytes(StandardCharsets.UTF_8))));

        assertEquals("El archivo no es un correo .eml válido", error.getMessage());
    }

    @Test
    void rechazaUnCorreoSinTexto() {
        String eml = """
                From: Cliente Demo <cliente@example.com>
                Subject: Vacío
                MIME-Version: 1.0
                Content-Type: text/plain; charset=UTF-8

                """;

        ApiException error = assertThrows(ApiException.class, () -> extractor.extraer(archivo("vacio.eml", eml)));

        assertTrue(error.getMessage().contains("No se pudo extraer texto"));
    }

    private MockMultipartFile archivo(String nombre, String contenido) {
        return archivo(nombre, contenido.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile archivo(String nombre, byte[] contenido) {
        return new MockMultipartFile("file", nombre, "message/rfc822", contenido);
    }
}
