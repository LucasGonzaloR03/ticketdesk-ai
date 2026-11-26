package com.ticketdesk.ticket;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.ticket.dto.AssignRequest;
import com.ticketdesk.ticket.dto.CreateTicketRequest;
import com.ticketdesk.ticket.dto.TicketResponse;
import com.ticketdesk.ticket.dto.UpdateTicketRequest;
import com.ticketdesk.user.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final CurrentUser currentUser;
    private final TicketService tickets;

    public TicketController(CurrentUser currentUser, TicketService tickets) {
        this.currentUser = currentUser;
        this.tickets = tickets;
    }

    @PostMapping
    public TicketResponse create(@Valid @RequestBody CreateTicketRequest request) {
        return tickets.create(currentUser.get(), request);
    }

    @GetMapping
    public List<TicketResponse> list(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Category category) {
        return tickets.list(currentUser.get(), status, priority, category);
    }

    @GetMapping("/{id}")
    public TicketResponse detail(@PathVariable Long id) {
        return tickets.detail(id, currentUser.get());
    }

    @PatchMapping("/{id}")
    public TicketResponse patch(@PathVariable Long id, @RequestBody UpdateTicketRequest request) {
        return tickets.patch(id, currentUser.get(), request);
    }

    @PutMapping("/{id}/assignee")
    public TicketResponse assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request) {
        return tickets.assign(id, currentUser.get(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        tickets.delete(id, currentUser.get());
    }
}
