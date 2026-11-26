package com.ticketdesk.ai;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ticketdesk.ai.AiProviderResolver.Seleccion;
import com.ticketdesk.ai.dto.ClassificationResponse;
import com.ticketdesk.ai.dto.SummaryResponse;
import com.ticketdesk.ai.dto.SuggestReplyResponse;
import com.ticketdesk.comment.TicketComment;
import com.ticketdesk.comment.TicketCommentRepository;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.ticket.TicketService;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

/**
 * Las tres acciones son ayudas, no automatismos: clasificar y sugerir respuesta
 * no cambian el ticket; el resumen sí se guarda en tickets.summary.
 */
@Service
@Transactional
public class AiService {

    private final TicketService tickets;
    private final TicketCommentRepository comments;
    private final CurrentUser currentUser;
    private final AiProviderResolver resolver;

    public AiService(TicketService tickets, TicketCommentRepository comments,
            CurrentUser currentUser, AiProviderResolver resolver) {
        this.tickets = tickets;
        this.comments = comments;
        this.currentUser = currentUser;
        this.resolver = resolver;
    }

    public ClassificationResponse classify(Long id, User actor) {
        validar(actor);
        Ticket ticket = tickets.buscarVisible(id, actor);
        Seleccion seleccion = resolver.resolver(actor);
        AiClassification resultado = seleccion.provider().classify(
                AiPrompts.classify(ticket.getTitulo(), ticket.getDescripcion()),
                seleccion.modelo(), seleccion.apiKey());
        return new ClassificationResponse(resultado.categoria(), resultado.prioridad(),
                resultado.motivo(), seleccion.provider().nombre());
    }

    public SummaryResponse summary(Long id, User actor) {
        validar(actor);
        Ticket ticket = tickets.buscarVisible(id, actor);
        Prompt prompt = AiPrompts.summarize(ticket.getTitulo(), ticket.getDescripcion(), comentarios(id));
        Seleccion seleccion = resolver.resolver(actor);
        String resumen = seleccion.provider().summarize(prompt, seleccion.modelo(), seleccion.apiKey());

        ticket.setSummary(resumen);
        ticket.setUpdatedAt(Instant.now());
        return new SummaryResponse(resumen, seleccion.provider().nombre());
    }

    public SuggestReplyResponse suggestReply(Long id, User actor) {
        validar(actor);
        Ticket ticket = tickets.buscarVisible(id, actor);
        Prompt prompt = AiPrompts.suggestReply(ticket.getTitulo(), ticket.getDescripcion(), comentarios(id));
        Seleccion seleccion = resolver.resolver(actor);
        String borrador = seleccion.provider().suggestReply(prompt, seleccion.modelo(), seleccion.apiKey());
        return new SuggestReplyResponse(borrador, seleccion.provider().nombre());
    }

    private void validar(User actor) {
        currentUser.requireRole(actor, Role.AGENT, Role.ADMIN);
    }

    private List<String> comentarios(Long ticketId) {
        return comments.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .map(TicketComment::getBody)
                .toList();
    }
}
