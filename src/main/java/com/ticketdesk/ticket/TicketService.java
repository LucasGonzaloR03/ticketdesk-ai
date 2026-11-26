package com.ticketdesk.ticket;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

@Service
@Transactional
public class TicketService {

    private final TicketRepository tickets;
    private final UserRepository users;
    private final TicketEventService eventos;
    private final CurrentUser currentUser;
    private final EmbeddingService embeddings;

    public TicketService(TicketRepository tickets, UserRepository users,
            TicketEventService eventos, CurrentUser currentUser, EmbeddingService embeddings) {
        this.tickets = tickets;
        this.users = users;
        this.eventos = eventos;
        this.currentUser = currentUser;
        this.embeddings = embeddings;
    }

    public TicketResponse create(User actor, CreateTicketRequest request) {
        Ticket ticket = new Ticket();
        ticket.setTitulo(request.titulo());
        ticket.setDescripcion(request.descripcion());
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setPriority(request.priority() == null ? Priority.MEDIUM : request.priority());
        ticket.setCategory(request.category() == null ? Category.OTHER : request.category());
        ticket.setSource(request.source() == null ? TicketSource.MANUAL : request.source());
        ticket.setRequester(actor);
        Ticket guardado = tickets.save(ticket);
        eventos.record(guardado, actor, TicketEventService.CREADO, null, TicketStatus.OPEN.name());
        embeddings.indexar(guardado);
        return TicketResponse.from(guardado);
    }

    public List<TicketResponse> list(User actor, TicketStatus status, Priority priority, Category category) {
        Stream<Ticket> visibles = actor.getRole() == Role.CLIENT
                ? tickets.findAllByRequesterId(actor.getId()).stream()
                : tickets.findAll().stream();
        return visibles
                .filter(t -> status == null || t.getStatus() == status)
                .filter(t -> priority == null || t.getPriority() == priority)
                .filter(t -> category == null || t.getCategory() == category)
                .sorted(Comparator.comparing(Ticket::getCreatedAt).reversed())
                .map(TicketResponse::from)
                .toList();
    }

    public TicketResponse detail(Long id, User actor) {
        return TicketResponse.from(buscarVisible(id, actor));
    }

    public TicketResponse patch(Long id, User actor, UpdateTicketRequest request) {
        currentUser.requireRole(actor, Role.AGENT, Role.ADMIN);
        Ticket ticket = buscarVisible(id, actor);

        if (request.titulo() != null && request.titulo().isBlank()) {
            throw ApiException.badRequest("El título no puede estar vacío");
        }
        if (request.descripcion() != null && request.descripcion().isBlank()) {
            throw ApiException.badRequest("La descripción no puede estar vacía");
        }

        boolean textoCambio = false;
        if (request.titulo() != null && !java.util.Objects.equals(ticket.getTitulo(), request.titulo())) {
            eventos.record(ticket, actor, TicketEventService.TITULO_CAMBIADO,
                    ticket.getTitulo(), request.titulo());
            ticket.setTitulo(request.titulo());
            textoCambio = true;
        }
        if (request.descripcion() != null
                && !java.util.Objects.equals(ticket.getDescripcion(), request.descripcion())) {
            eventos.record(ticket, actor, TicketEventService.DESCRIPCION_CAMBIADA,
                    ticket.getDescripcion(), request.descripcion());
            ticket.setDescripcion(request.descripcion());
            textoCambio = true;
        }
        if (request.status() != null && ticket.getStatus() != request.status()) {
            eventos.record(ticket, actor, TicketEventService.ESTADO_CAMBIADO,
                    ticket.getStatus().name(), request.status().name());
            ticket.setStatus(request.status());
        }
        if (request.priority() != null && ticket.getPriority() != request.priority()) {
            eventos.record(ticket, actor, TicketEventService.PRIORIDAD_CAMBIADA,
                    ticket.getPriority().name(), request.priority().name());
            ticket.setPriority(request.priority());
        }
        if (request.category() != null && ticket.getCategory() != request.category()) {
            eventos.record(ticket, actor, TicketEventService.CATEGORIA_CAMBIADA,
                    ticket.getCategory().name(), request.category().name());
            ticket.setCategory(request.category());
        }
        ticket.setUpdatedAt(Instant.now());
        if (textoCambio) {
            embeddings.indexar(ticket);
        }
        return TicketResponse.from(ticket);
    }

    public TicketResponse assign(Long id, User actor, AssignRequest request) {
        currentUser.requireRole(actor, Role.AGENT, Role.ADMIN);
        Ticket ticket = buscarVisible(id, actor);
        User agente = users.findById(request.assigneeId())
                .orElseThrow(() -> ApiException.badRequest("No existe el usuario " + request.assigneeId()));
        if (agente.getRole() != Role.AGENT && agente.getRole() != Role.ADMIN) {
            throw ApiException.badRequest("El asignatario debe ser AGENT o ADMIN");
        }
        String anterior = ticket.getAssignee() == null ? null : ticket.getAssignee().getName();
        if (!java.util.Objects.equals(anterior, agente.getName())) {
            eventos.record(ticket, actor, TicketEventService.ASIGNADO, anterior, agente.getName());
            ticket.setAssignee(agente);
            ticket.setUpdatedAt(Instant.now());
        }
        return TicketResponse.from(ticket);
    }

    public void delete(Long id, User actor) {
        currentUser.requireRole(actor, Role.AGENT, Role.ADMIN);
        tickets.delete(buscarVisible(id, actor));
    }

    public Ticket buscarVisible(Long id, User actor) {
        Ticket ticket = tickets.findById(id)
                .orElseThrow(() -> ApiException.notFound("No existe el ticket " + id));
        if (actor.getRole() == Role.CLIENT && !ticket.getRequester().getId().equals(actor.getId())) {
            throw ApiException.notFound("No existe el ticket " + id);
        }
        return ticket;
    }
}
