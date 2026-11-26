package com.ticketdesk.embedding;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Embeddings deterministas y locales: el mismo texto siempre da el mismo
 * vector. No es semántica real (no entiende sinónimos), pero captura parecido
 * por palabras y hace que la búsqueda vectorial con pgvector funcione sin API
 * key ni modelos pesados. Se puede reemplazar por otro EmbeddingProvider.
 */
@Component
public class LocalHashEmbeddingProvider implements EmbeddingProvider {

    public static final int DIMENSIONES = 384;

    private static final int MAX_TOKENS = 512;
    private static final Pattern NO_ALFANUMERICO = Pattern.compile("[^\\p{L}\\p{N}]+");

    @Override
    public String nombre() {
        return "HASH-LOCAL-384";
    }

    @Override
    public int dimensiones() {
        return DIMENSIONES;
    }

    @Override
    public float[] embed(String texto) {
        float[] vector = new float[DIMENSIONES];
        List<String> tokens = tokenizar(texto);
        if (tokens.isEmpty()) {
            tokens = List.of("sin_texto");
        }

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            sumar(vector, token, 1.0f);
            sumarTrigramas(vector, token);
            if (i + 1 < tokens.size()) {
                sumar(vector, token + "_" + tokens.get(i + 1), 0.5f);
            }
        }
        normalizar(vector);
        return vector;
    }

    private List<String> tokenizar(String texto) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }
        String sinAcentos = java.text.Normalizer
                .normalize(texto.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String[] partes = NO_ALFANUMERICO.split(sinAcentos);
        List<String> tokens = new ArrayList<>();
        for (String parte : partes) {
            if (parte.length() >= 3 && tokens.size() < MAX_TOKENS) {
                tokens.add(parte);
            }
        }
        return tokens;
    }

    private void sumar(float[] vector, String token, float peso) {
        vector[ indice(token) ] += peso;
    }

    /** Trigrams con marca de inicio/fin: 'pago' y 'pagar' comparten parte del vector. */
    private void sumarTrigramas(float[] vector, String token) {
        if (token.length() < 4) {
            return;
        }
        String relleno = "^" + token + "$";
        for (int i = 0; i + 2 < relleno.length(); i++) {
            sumar(vector, "tri_" + relleno.substring(i, i + 3), 0.5f);
        }
    }

    /**
     * Usa SHA-256 en vez de un hash de Java para que el resultado sea estable
     * entre JVMs y no dependa de implementaciones internas.
     */
    private int indice(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            int valor = ((digest[0] & 0xFF) << 24)
                    | ((digest[1] & 0xFF) << 16)
                    | ((digest[2] & 0xFF) << 8)
                    | (digest[3] & 0xFF);
            return Math.floorMod(valor, DIMENSIONES);
        } catch (NoSuchAlgorithmException imposible) {
            throw new IllegalStateException("SHA-256 no está disponible", imposible);
        }
    }

    private void normalizar(float[] vector) {
        double sumaCuadrados = 0.0;
        for (float valor : vector) {
            sumaCuadrados += (double) valor * valor;
        }
        if (sumaCuadrados == 0.0) {
            vector[0] = 1.0f;
            return;
        }
        double norma = Math.sqrt(sumaCuadrados);
        for (int i = 0; i < vector.length; i++) {
            vector[i] = (float) (vector[i] / norma);
        }
    }
}
