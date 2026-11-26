package com.ticketdesk.embedding;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LocalHashEmbeddingProviderTest {

    private final LocalHashEmbeddingProvider provider = new LocalHashEmbeddingProvider();

    @Test
    void generaUnVectorDe384DimensionesNormalizado() {
        float[] vector = provider.embed("No puedo pagar con tarjeta");

        assertEquals(384, vector.length);
        assertEquals(1.0, normaAlCuadrado(vector), 0.00001);
    }

    @Test
    void esDeterministaEInsensibleAMayusculasYAcentos() {
        float[] original = provider.embed("No puedo pagar con tarjeta");

        assertArrayEquals(original, provider.embed("No puedo pagar con tarjeta"), 0.0f);
        assertArrayEquals(original, provider.embed("NO PUEDO PAGAR CON TARJETA"), 0.0f);
        assertArrayEquals(original, provider.embed("nó púedo pagár con tárjeta"), 0.0f);
    }

    @Test
    void textosParecidosTienenMayorSimilitudQueTextosDistintos() {
        float[] base = provider.embed("No puedo pagar con tarjeta, error 500 en checkout");
        float[] parecido = provider.embed("Error 500 al pagar con tarjeta en el checkout");
        float[] distinto = provider.embed("La impresora del servidor no imprime documentos");

        assertTrue(similitud(base, parecido) > similitud(base, distinto));
    }

    @Test
    void unTextoSinPalabrasValidasNoDaUnVectorCero() {
        float[] vector = provider.embed("  !! ??  ");

        assertEquals(384, vector.length);
        assertEquals(1.0, normaAlCuadrado(vector), 0.00001);
    }

    private double similitud(float[] a, float[] b) {
        double producto = 0.0;
        for (int i = 0; i < a.length; i++) {
            producto += (double) a[i] * b[i];
        }
        return producto;
    }

    private double normaAlCuadrado(float[] vector) {
        double suma = 0.0;
        for (float valor : vector) {
            suma += (double) valor * valor;
        }
        return suma;
    }
}
