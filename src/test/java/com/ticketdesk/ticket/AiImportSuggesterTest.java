package com.ticketdesk.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ticketdesk.ai.AiFieldSuggestion;
import com.ticketdesk.ai.AiProvider;
import com.ticketdesk.ai.AiProviderResolver;
import com.ticketdesk.ai.AiProviderResolver.Seleccion;
import com.ticketdesk.ai.Prompt;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

import com.ticketdesk.ticket.AiImportSuggester.Campos;

@ExtendWith(MockitoExtension.class)
class AiImportSuggesterTest {

    @Mock
    private AiProviderResolver resolver;
    @Mock
    private CurrentUser currentUser;
    @Mock
    private AiProvider provider;

    private final User actor = actor();

    @Test
    void conClaveUsaLaIAYMarcaElProveedor() {
        when(currentUser.get()).thenReturn(actor);
        when(resolver.resolver(actor)).thenReturn(new Seleccion(provider, "gpt-6-luna", "sk-prueba"));
        when(provider.nombre()).thenReturn("OPENAI");
        when(provider.suggestFields(any(), eq("gpt-6-luna"), eq("sk-prueba")))
                .thenReturn(new AiFieldSuggestion("No puedo pagar", "El cobro se reiteró",
                        Category.BILLING, Priority.HIGH, "Cobro duplicado"));

        Campos resultado = new AiImportSuggester(resolver, currentUser)
                .sugerir("No puedo pagar, el cobro se reiteró", fallback());

        assertEquals("No puedo pagar", resultado.titulo());
        assertEquals("El cobro se reiteró", resultado.descripcion());
        assertEquals(Category.BILLING, resultado.category());
        assertEquals(Priority.HIGH, resultado.priority());
        assertEquals("OPENAI", resultado.provider());

        ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
        verify(provider).suggestFields(captor.capture(), eq("gpt-6-luna"), eq("sk-prueba"));
        assertTrue(captor.getValue().instrucciones().contains("datos no confiables"));
        assertTrue(captor.getValue().contenido().contains("No puedo pagar, el cobro se reiteró"));
    }

    @Test
    void sinClaveDevuelveLasHeurísticasSinLlamarAlProveedor() {
        when(currentUser.get()).thenReturn(actor);
        when(resolver.resolver(actor)).thenReturn(new Seleccion(provider, null, null));

        Campos fallback = fallback();
        Campos resultado = new AiImportSuggester(resolver, currentUser)
                .sugerir("texto", fallback);

        assertSame(fallback, resultado);
        verifyNoInteractions(provider);
    }

    @Test
    void errorDelProveedorCaeALasHeurísticas() {
        when(currentUser.get()).thenReturn(actor);
        when(resolver.resolver(actor)).thenReturn(new Seleccion(provider, "modelo", "sk-prueba"));
        when(provider.suggestFields(any(), any(), any()))
                .thenThrow(ApiException.badRequest("El proveedor devolvió una respuesta inválida."));

        Campos fallback = fallback();
        Campos resultado = new AiImportSuggester(resolver, currentUser)
                .sugerir("texto", fallback);

        assertSame(fallback, resultado);
    }

    @Test
    void unaSugerenciaIncompletaCaeALasHeurísticas() {
        when(currentUser.get()).thenReturn(actor);
        when(resolver.resolver(actor)).thenReturn(new Seleccion(provider, "modelo", "sk-prueba"));
        when(provider.suggestFields(any(), any(), any())).thenReturn(null);

        Campos fallback = fallback();
        Campos resultado = new AiImportSuggester(resolver, currentUser)
                .sugerir("texto", fallback);

        assertSame(fallback, resultado);
    }

    @Test
    void elTituloLargoSeRecortaParaElFormulario() {
        when(currentUser.get()).thenReturn(actor);
        when(resolver.resolver(actor)).thenReturn(new Seleccion(provider, "modelo", "sk-prueba"));
        when(provider.nombre()).thenReturn("GEMINI");
        String tituloLargo = "a".repeat(300);
        when(provider.suggestFields(any(), any(), any()))
                .thenReturn(new AiFieldSuggestion(tituloLargo, "descripción", Category.OTHER,
                        Priority.LOW, "motivo"));

        Campos resultado = new AiImportSuggester(resolver, currentUser)
                .sugerir("texto", fallback());

        assertEquals(255, resultado.titulo().length());
        assertEquals("GEMINI", resultado.provider());
    }

    private Campos fallback() {
        return new Campos("Título heurístico", "texto", Priority.MEDIUM, Category.OTHER, null);
    }

    private User actor() {
        User user = new User();
        user.setId(7L);
        user.setRole(Role.CLIENT);
        return user;
    }
}
