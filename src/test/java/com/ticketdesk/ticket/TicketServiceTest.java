package com.ticketdesk.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.embedding.EmbeddingService;
import com.ticketdesk.event.TicketEventService;
import com.ticketdesk.ticket.dto.AssignRequest;
import com.ticketdesk.ticket.dto.CreateTicketRequest;
import com.ticketdesk.ticket.dto.TicketResponse;
import com.ticketdesk.ticket.dto.UpdateTicketRequest;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;
import com.ticketdesk.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository tickets;
    @Mock
    private UserRepository users;
    @Mock
    private TicketEventService eventos;
    @Mock
    private CurrentUser currentUser;
    @Mock
    private EmbeddingService embeddings;
    @InjectMocks
    private TicketService service;

    @Test
    void crearAplicaValoresPorDefectoYRegistraEvento() {
        User cliente = usuario(1L, "Cliente", Role.CLIENT);
        when(tickets.save(any(Ticket.class))).thenAnswer(invocacion -> {
            Ticket guardado = invocacion.getArgument(0);
            guardado.setId(10L);
            guardado.setCreatedAt(Instant.now());
            return guardado;
        });

        TicketResponse respuesta = service.create(cliente, new CreateTicketRequest("No funciona", "Detalle", null, null));

        assertEquals(TicketStatus.OPEN, respuesta.status());
        assertEquals(Priority.MEDIUM, respuesta.priority());
        assertEquals(Category.OTHER, respuesta.category());
        assertEquals("Cliente", respuesta.requesterName());
        verify(eventos).record(any(Ticket.class), eq(cliente), eq(TicketEventService.CREADO), isNull(), eq("OPEN"));
        verify(embeddings).indexar(any(Ticket.class));
    }

    @Test
    void elClienteSoloListaSusPropiosTickets() {
        User cliente = usuario(1L, "Cliente", Role.CLIENT);
        Ticket propio = ticket(cliente);
        when(tickets.findAllByRequesterId(1L)).thenReturn(List.of(propio));

        List<TicketResponse> respuesta = service.list(cliente, null, null, null);

        assertEquals(1, respuesta.size());
        assertEquals(10L, respuesta.get(0).id());
        verify(tickets, never()).findAll();
    }

    @Test
    void elClienteNoPuedeModificarUnTicket() {
        User cliente = usuario(1L, "Cliente", Role.CLIENT);
        doThrow(ApiException.forbidden("no")).when(currentUser)
                .requireRole(cliente, Role.AGENT, Role.ADMIN);

        assertThrows(ApiException.class,
                () -> service.patch(10L, cliente,
                        new UpdateTicketRequest(null, null, TicketStatus.RESOLVED, null, null)));
        verify(tickets, never()).findById(any());
    }

    @Test
    void elCambioDeEstadoRegistraUnEvento() {
        User agente = usuario(2L, "Agente", Role.AGENT);
        Ticket ticket = ticket(usuario(1L, "Cliente", Role.CLIENT));
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));

        TicketResponse respuesta = service.patch(10L, agente,
                new UpdateTicketRequest(null, null, TicketStatus.IN_PROGRESS, null, null));

        assertEquals(TicketStatus.IN_PROGRESS, respuesta.status());
        verify(eventos).record(ticket, agente, TicketEventService.ESTADO_CAMBIADO, "OPEN", "IN_PROGRESS");
    }

    @Test
    void cambiarElTituloRegistraElEventoYReindexa() {
        User agente = usuario(2L, "Agente", Role.AGENT);
        Ticket ticket = ticket(usuario(1L, "Cliente", Role.CLIENT));
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));

        service.patch(10L, agente, new UpdateTicketRequest("Nuevo título", null, null, null, null));

        verify(eventos).record(ticket, agente, TicketEventService.TITULO_CAMBIADO,
                "No funciona", "Nuevo título");
        verify(embeddings).indexar(ticket);
    }

    @Test
    void noSePuedeAsignarUnTicketACliente() {
        User agente = usuario(2L, "Agente", Role.AGENT);
        User cliente = usuario(1L, "Cliente", Role.CLIENT);
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket(cliente)));
        when(users.findById(1L)).thenReturn(Optional.of(cliente));

        assertThrows(ApiException.class, () -> service.assign(10L, agente, new AssignRequest(1L)));
        verify(eventos, never()).record(any(), any(), any(), any(), any());
    }

    private User usuario(Long id, String nombre, Role rol) {
        User usuario = new User();
        usuario.setId(id);
        usuario.setName(nombre);
        usuario.setRole(rol);
        return usuario;
    }

    private Ticket ticket(User requester) {
        Ticket ticket = new Ticket();
        ticket.setId(10L);
        ticket.setTitulo("No funciona");
        ticket.setDescripcion("Detalle");
        ticket.setRequester(requester);
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setPriority(Priority.MEDIUM);
        ticket.setCategory(Category.OTHER);
        ticket.setCreatedAt(Instant.now());
        ticket.setUpdatedAt(Instant.now());
        return ticket;
    }
}
