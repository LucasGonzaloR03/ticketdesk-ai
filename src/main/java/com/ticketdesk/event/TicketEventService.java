package com.ticketdesk.event;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.event.dto.TicketEventResponse;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

@Service
public class TicketEventService {

    public static final String CREADO = "CREATED";
    public static final String TITULO_CAMBIADO = "TITLE_CHANGED";
    public static final String DESCRIPCION_CAMBIADA = "DESCRIPTION_CHANGED";
    public static final String ESTADO_CAMBIADO = "STATUS_CHANGED";
    public static final String PRIORIDAD_CAMBIADA = "PRIORITY_CHANGED";
    public static final String CATEGORIA_CAMBIADA = "CATEGORY_CHANGED";
    public static final String ASIGNADO = "ASSIGNED";

    private final TicketEventRepository eventos;
    private final CurrentUser currentUser;

    public TicketEventService(TicketEventRepository eventos, CurrentUser currentUser) {
        this.eventos = eventos;
        this.currentUser = currentUser;
    }

    public void record(Ticket ticket, User actor, String tipo, String valorViejo, String valorNuevo) {
        TicketEvent evento = new TicketEvent();
        evento.setTicket(ticket);
        evento.setActor(actor);
        evento.setType(tipo);
        evento.setOldValue(valorViejo);
        evento.setNewValue(valorNuevo);
        eventos.save(evento);
    }

    public List<TicketEventResponse> history(Long ticketId, User actor) {
        currentUser.requireRole(actor, Role.AGENT, Role.ADMIN);
        if (eventos.findByTicketIdOrderByCreatedAtAsc(ticketId).isEmpty()) {
            throw ApiException.notFound("No hay historial para el ticket " + ticketId);
        }
        return eventos.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .map(TicketEventResponse::from)
                .toList();
    }
}
