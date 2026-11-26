package com.ticketdesk.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.ticketdesk.ai.AiProviderResolver.Seleccion;
import com.ticketdesk.ai.dto.ClassificationResponse;
import com.ticketdesk.ai.dto.SummaryResponse;
import com.ticketdesk.ai.dto.SuggestReplyResponse;
import com.ticketdesk.comment.TicketComment;
import com.ticketdesk.comment.TicketCommentRepository;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.ticket.TicketService;
import com.ticketdesk.ticket.TicketStatus;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock
    private TicketService tickets;
    @Mock
    private TicketCommentRepository comments;
    @Mock
    private AiProviderResolver resolver;
    @Mock
    private AiProvider provider;

    private final User agente = agente();
    private final Ticket ticket = ticket();
    private AiService service;

    @BeforeEach
    void setUp() {
        service = new AiService(tickets, comments, new CurrentUser(), resolver);
    }

    @Test
    void clasificarEsSugerenciaYNoModificaElTicket() {
        when(tickets.buscarVisible(1L, agente)).thenReturn(ticket);
        when(resolver.resolver(agente)).thenReturn(new Seleccion(provider, null, null));
        when(provider.nombre()).thenReturn("MOCK");
        when(provider.classify(any(Prompt.class), isNull(), isNull()))
                .thenReturn(new AiClassification(Category.TECHNICAL, Priority.HIGH, "motivo"));

        ClassificationResponse respuesta = service.classify(1L, agente);

        assertEquals(Category.TECHNICAL, respuesta.categoria());
        assertEquals(Priority.HIGH, respuesta.prioridad());
        assertEquals("MOCK", respuesta.provider());
        assertNull(ticket.getCategory());
        assertEquals(Priority.MEDIUM, ticket.getPriority());
        verify(provider).classify(any(Prompt.class), isNull(), isNull());
    }

    @Test
    void resumenSiSeGuardaEnElTicket() {
        TicketComment comentario = new TicketComment();
        comentario.setBody("Ya reinicié el servicio");
        when(tickets.buscarVisible(1L, agente)).thenReturn(ticket);
        when(comments.findByTicketIdOrderByCreatedAtAsc(1L)).thenReturn(List.of(comentario));
        when(resolver.resolver(agente)).thenReturn(new Seleccion(provider, null, null));
        when(provider.nombre()).thenReturn("MOCK");
        when(provider.summarize(any(Prompt.class), isNull(), isNull())).thenReturn("resumen generado");

        SummaryResponse respuesta = service.summary(1L, agente);

        assertEquals("resumen generado", respuesta.resumen());
        assertEquals("resumen generado", ticket.getSummary());
        assertNotNull(ticket.getUpdatedAt());
        ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
        verify(provider).summarize(captor.capture(), isNull(), isNull());
        assertTrue(captor.getValue().contenido().contains("Ya reinicié el servicio"));
    }

    @Test
    void sugerirRespuestaNoEscribeEnElTicket() {
        when(tickets.buscarVisible(1L, agente)).thenReturn(ticket);
        when(comments.findByTicketIdOrderByCreatedAtAsc(1L)).thenReturn(List.of());
        when(resolver.resolver(agente)).thenReturn(new Seleccion(provider, null, null));
        when(provider.nombre()).thenReturn("MOCK");
        when(provider.suggestReply(any(Prompt.class), isNull(), isNull())).thenReturn("borrador");

        SuggestReplyResponse respuesta = service.suggestReply(1L, agente);

        assertEquals("borrador", respuesta.borrador());
        assertEquals("MOCK", respuesta.provider());
        assertNull(ticket.getSummary());
    }

    @Test
    void unClienteNoPuedeUsarLasFuncionesDeIa() {
        User cliente = new User();
        cliente.setId(2L);
        cliente.setRole(Role.CLIENT);

        ApiException error = assertThrows(ApiException.class, () -> service.classify(1L, cliente));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verifyNoInteractions(tickets, comments, resolver, provider);
    }

    @Test
    void elErrorDelProveedorRealSePropagaAlController() {
        when(tickets.buscarVisible(1L, agente)).thenReturn(ticket);
        when(resolver.resolver(agente)).thenThrow(ApiException.badRequest(
                "No hay API key configurada. Cargala con PUT /api/me/ai-settings"));

        ApiException error = assertThrows(ApiException.class, () -> service.classify(1L, agente));

        assertTrue(error.getMessage().contains("PUT /api/me/ai-settings"));
    }

    private User agente() {
        User user = new User();
        user.setId(5L);
        user.setRole(Role.AGENT);
        return user;
    }

    private Ticket ticket() {
        Ticket ticket = new Ticket();
        ticket.setId(1L);
        ticket.setTitulo("No puedo pagar");
        ticket.setDescripcion("Error 500 al confirmar");
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setPriority(Priority.MEDIUM);
        return ticket;
    }
}
