package com.ticketdesk.comment;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ticketdesk.comment.dto.CommentResponse;
import com.ticketdesk.comment.dto.CreateCommentRequest;
import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.ticket.TicketRepository;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

@Service
@Transactional
public class CommentService {

    private final TicketCommentRepository comments;
    private final TicketRepository tickets;
    private final CurrentUser currentUser;

    public CommentService(TicketCommentRepository comments, TicketRepository tickets, CurrentUser currentUser) {
        this.comments = comments;
        this.tickets = tickets;
        this.currentUser = currentUser;
    }

    public CommentResponse add(Long ticketId, User actor, CreateCommentRequest request) {
        Ticket ticket = visible(ticketId, actor);
        if (request.internal()) {
            currentUser.requireRole(actor, Role.AGENT, Role.ADMIN);
        }
        TicketComment comment = new TicketComment();
        comment.setTicket(ticket);
        comment.setAuthor(actor);
        comment.setBody(request.body());
        comment.setInternal(request.internal());
        return CommentResponse.from(comments.save(comment));
    }

    public List<CommentResponse> list(Long ticketId, User actor) {
        visible(ticketId, actor);
        return comments.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .filter(comment -> actor.getRole() != Role.CLIENT || !comment.isInternal())
                .map(CommentResponse::from)
                .toList();
    }

    private Ticket visible(Long ticketId, User actor) {
        Ticket ticket = tickets.findById(ticketId)
                .orElseThrow(() -> ApiException.notFound("No existe el ticket " + ticketId));
        if (actor.getRole() == Role.CLIENT && !ticket.getRequester().getId().equals(actor.getId())) {
            throw ApiException.notFound("No existe el ticket " + ticketId);
        }
        return ticket;
    }
}
