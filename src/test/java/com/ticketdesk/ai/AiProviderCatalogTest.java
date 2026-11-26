package com.ticketdesk.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.ticketdesk.common.ApiException;

class AiProviderCatalogTest {

    private final AiProviderCatalog catalogo = new AiProviderCatalog();

    @Test
    void elCatalogoIncluyeMockYTresProveedoresReales() {
        assertEquals(4, catalogo.todos().size());
        assertEquals("MOCK", catalogo.buscar("mock").id());
        assertTrue(catalogo.buscar("OPENAI").requiereApiKey());
        assertEquals(3, catalogo.buscar("ANTHROPIC").modelos().size());
    }

    @Test
    void modeloVacioUsaElModeloPorDefectoYMockNoTieneModelo() {
        assertEquals("gpt-6-luna", catalogo.modelo("OPENAI", null));
        assertEquals("claude-haiku-5-5", catalogo.modelo("ANTHROPIC", "  "));
        assertNull(catalogo.modelo("MOCK", "gpt-6-luna"));
    }

    @Test
    void rechazaUnModeloQueNoPerteneceAlProveedor() {
        ApiException error = assertThrows(ApiException.class,
                () -> catalogo.modelo("GEMINI", "gpt-6-luna"));

        assertTrue(error.getMessage().contains("no está disponible"));
    }

    @Test
    void sugiereElPrefijoMasEspecifico() {
        assertEquals("ANTHROPIC", catalogo.sugerirPorClave("sk-ant-api03-1234"));
        assertEquals("OPENAI", catalogo.sugerirPorClave("sk-proj-1234"));
        assertEquals("OPENAI", catalogo.sugerirPorClave("sk-1234"));
        assertEquals("GEMINI", catalogo.sugerirPorClave("AIzaSy1234"));
        assertNull(catalogo.sugerirPorClave("clave-rara"));
    }
}
