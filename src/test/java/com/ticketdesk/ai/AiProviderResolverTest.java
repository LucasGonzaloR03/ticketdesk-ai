package com.ticketdesk.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ticketdesk.ai.AiProviderResolver.Seleccion;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.user.AiSettingsService;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;
import com.ticketdesk.user.dto.AiSettingsResponse;

@ExtendWith(MockitoExtension.class)
class AiProviderResolverTest {

    @Mock
    private AiSettingsService settings;
    @Mock
    private AiProvider mockProvider;
    @Mock
    private AiProvider openAiProvider;

    private final AiProviderCatalog catalogo = new AiProviderCatalog();
    private final User agente = agente();

    @Test
    void sinConfiguracionUsaMockSinPedirClave() {
        when(mockProvider.nombre()).thenReturn("MOCK");
        when(settings.get(agente)).thenReturn(new AiSettingsResponse(null, null, null, null));
        AiProviderResolver resolver = new AiProviderResolver(List.of(mockProvider), settings, catalogo);

        Seleccion seleccion = resolver.resolver(agente);

        assertSame(mockProvider, seleccion.provider());
        assertNull(seleccion.modelo());
        assertNull(seleccion.apiKey());
        verify(settings, never()).apiKey(any());
    }

    @Test
    void providerMockExplicitoTampocoPideClave() {
        when(mockProvider.nombre()).thenReturn("MOCK");
        when(settings.get(agente)).thenReturn(new AiSettingsResponse("mock", null, "****1234", null));
        AiProviderResolver resolver = new AiProviderResolver(List.of(mockProvider), settings, catalogo);

        Seleccion seleccion = resolver.resolver(agente);

        assertSame(mockProvider, seleccion.provider());
        assertNull(seleccion.apiKey());
        verify(settings, never()).apiKey(any());
    }

    @Test
    void proveedorRealSinClaveDaErrorConInstrucciones() {
        when(mockProvider.nombre()).thenReturn("MOCK");
        when(settings.get(agente)).thenReturn(new AiSettingsResponse("OPENAI", null, null, null));
        when(settings.apiKey(agente)).thenThrow(
                ApiException.badRequest("No hay API key configurada. Cargala con PUT /api/me/ai-settings"));
        AiProviderResolver resolver = new AiProviderResolver(List.of(mockProvider), settings, catalogo);

        ApiException error = assertThrows(ApiException.class, () -> resolver.resolver(agente));

        assertTrue(error.getMessage().contains("PUT /api/me/ai-settings"));
    }

    @Test
    void proveedorRealConClaveRecibeLaClaveYElModelo() {
        when(mockProvider.nombre()).thenReturn("MOCK");
        when(openAiProvider.nombre()).thenReturn("OPENAI");
        when(settings.get(agente)).thenReturn(new AiSettingsResponse("OPENAI", "gpt-6-luna", "****1234", null));
        when(settings.apiKey(agente)).thenReturn("sk-real-1234");
        AiProviderResolver resolver = new AiProviderResolver(
                List.of(mockProvider, openAiProvider), settings, catalogo);

        Seleccion seleccion = resolver.resolver(agente);

        assertSame(openAiProvider, seleccion.provider());
        assertEquals("gpt-6-luna", seleccion.modelo());
        assertEquals("sk-real-1234", seleccion.apiKey());
    }

    @Test
    void sinModeloUsaElModeloPorDefectoDelCatalogo() {
        when(mockProvider.nombre()).thenReturn("MOCK");
        when(openAiProvider.nombre()).thenReturn("OPENAI");
        when(settings.get(agente)).thenReturn(new AiSettingsResponse("OPENAI", null, "****1234", null));
        when(settings.apiKey(agente)).thenReturn("sk-real-1234");
        AiProviderResolver resolver = new AiProviderResolver(
                List.of(mockProvider, openAiProvider), settings, catalogo);

        Seleccion seleccion = resolver.resolver(agente);

        assertEquals("gpt-6-luna", seleccion.modelo());
    }

    @Test
    void proveedorDesconocidoDaErrorClaro() {
        when(mockProvider.nombre()).thenReturn("MOCK");
        when(settings.get(agente)).thenReturn(new AiSettingsResponse("OTRO", null, null, null));
        AiProviderResolver resolver = new AiProviderResolver(List.of(mockProvider), settings, catalogo);

        ApiException error = assertThrows(ApiException.class, () -> resolver.resolver(agente));

        assertTrue(error.getMessage().contains("todavía no está implementado"));
    }

    private User agente() {
        User user = new User();
        user.setId(5L);
        user.setRole(Role.AGENT);
        return user;
    }
}
