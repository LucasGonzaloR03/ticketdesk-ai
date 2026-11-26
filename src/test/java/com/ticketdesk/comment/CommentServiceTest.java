package com.ticketdesk.comment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

import com.ticketdesk.comment.dto.CommentResponse;
import com.ticketdesk.comment.dto.CreateCommentRequest;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.ticket.TicketRepository;
import com.ticketdesk.ticket.TicketStatus;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private TicketCommentRepository comments;
    @Mock
    private TicketRepository tickets;
    @Mock
    private CurrentUser currentUser;
    @InjectMocks
    private CommentService service;

    @Test
    void elClienteNoPuedeEscribirComentarioInterno() {
        User cliente = usuario(1L, "Cliente", Role.CLIENT);
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket(cliente)));
        doThrow(ApiException.forbidden("no")).when(currentUser).requireRole(cliente, Role.AGENT, Role.ADMIN);

        assertThrows(ApiException.class,
                () -> service.add(10L, cliente, new CreateCommentRequest("nota interna", true)));
        verify(comments, never()).save(any());
    }

    @Test
    void elClienteNoVeComentariosInternos() {
        User cliente = usuario(1L, "Cliente", Role.CLIENT);
        Ticket ticket = ticket(cliente);
        User agente = usuario(2L, "Agente", Role.AGENT);
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));
        when(comments.findByTicketIdOrderByCreatedAtAsc(10L))
                .thenReturn(List.of(comentario(1L, ticket, cliente, "público", false),
                        comentario(2L, ticket, agente, "interno", true)));

        List<CommentResponse> respuesta = service.list(10L, cliente);

        assertEquals(1, respuesta.size());
        assertFalse(respuesta.get(0).internal());
        assertEquals("público", respuesta.get(0).body());
    }

    @Test
    void elAgenteVeTodosLosComentarios() {
        User cliente = usuario(1L, "Cliente", Role.CLIENT);
        User agente = usuario(2L, "Agente", Role.AGENT);
        Ticket ticket = ticket(cliente);
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));
        when(comments.findByTicketIdOrderByCreatedAtAsc(10L))
                .thenReturn(List.of(comentario(1L, ticket, cliente, "público", false),
                        comentario(2L, ticket, agente, "interno", true)));

        List<CommentResponse> respuesta = service.list(10L, agente);

        assertEquals(2, respuesta.size());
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

    private TicketComment comentario(Long id, Ticket ticket, User author, String body, boolean internal) {
        TicketComment comment = new TicketComment();
        comment.setId(id);
        comment.setTicket(ticket);
        comment.setAuthor(author);
        comment.setBody(body);
        comment.setInternal(internal);
        comment.setCreatedAt(Instant.now());
        return comment;
    }
}
