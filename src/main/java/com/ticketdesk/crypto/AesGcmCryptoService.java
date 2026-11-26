package com.ticketdesk.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AesGcmCryptoService {

    public static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final String ALGORITMO = "AES/GCM/NoPadding";

    private final SecretKey key;
    private final SecureRandom aleatorio = new SecureRandom();

    public AesGcmCryptoService(@Value("${app.crypto.master-key}") String masterKey) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(masterKey);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("MASTER_KEY debe estar codificada en base64", ex);
        }
        if (bytes.length != 32) {
            throw new IllegalStateException("MASTER_KEY debe tener 32 bytes para AES-256");
        }
        this.key = new SecretKeySpec(bytes, "AES");
    }

    public Ciphertext encrypt(String texto, byte[] aad) {
        byte[] iv = new byte[IV_BYTES];
        aleatorio.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(aad);
            return new Ciphertext(cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8)), iv);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo cifrar la clave", ex);
        }
    }

    public String decrypt(byte[] cifrado, byte[] iv, byte[] aad) {
        if (iv == null || iv.length != IV_BYTES) {
            throw new IllegalArgumentException("El IV debe tener 12 bytes");
        }
        try {
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(aad);
            return new String(cipher.doFinal(cifrado), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo descifrar la clave", ex);
        }
    }
}
