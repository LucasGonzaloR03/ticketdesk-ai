package com.ticketdesk.crypto;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Base64;

import org.junit.jupiter.api.Test;

class CryptoServiceTest {

    private static final String MASTER_KEY = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes(UTF_8));
    private static final byte[] AAD = "1".getBytes(UTF_8);

    private final AesGcmCryptoService crypto = new AesGcmCryptoService(MASTER_KEY);

    @Test
    void cifraYDescifraConElMismoContexto() {
        Ciphertext cifrado = crypto.encrypt("sk-prueba-1234", AAD);

        assertEquals("sk-prueba-1234", crypto.decrypt(cifrado.encrypted(), cifrado.iv(), AAD));
        assertEquals(12, cifrado.iv().length);
        assertEquals(30, cifrado.encrypted().length);
    }

    @Test
    void cadaCifradoUsaUnIvDistinto() {
        Ciphertext primero = crypto.encrypt("sk-prueba-1234", AAD);
        Ciphertext segundo = crypto.encrypt("sk-prueba-1234", AAD);

        assertNotEquals(0, Arrays.compare(primero.iv(), segundo.iv()));
        assertNotEquals(0, Arrays.compare(primero.encrypted(), segundo.encrypted()));
        assertArrayEquals(AAD, "1".getBytes(UTF_8));
    }

    @Test
    void rechazaCifradoManipulado() {
        Ciphertext cifrado = crypto.encrypt("sk-prueba-1234", AAD);
        cifrado.encrypted()[0] ^= 1;

        assertThrows(IllegalStateException.class,
                () -> crypto.decrypt(cifrado.encrypted(), cifrado.iv(), AAD));
    }

    @Test
    void rechazaOtroContextoDeUsuario() {
        Ciphertext cifrado = crypto.encrypt("sk-prueba-1234", AAD);

        assertThrows(IllegalStateException.class,
                () -> crypto.decrypt(cifrado.encrypted(), cifrado.iv(), "2".getBytes(UTF_8)));
    }

    @Test
    void exigeMasterKeyDe32Bytes() {
        String corta = Base64.getEncoder().encodeToString("abcdef".getBytes(UTF_8));

        assertThrows(IllegalStateException.class, () -> new AesGcmCryptoService(corta));
    }
}
