package com.ticketdesk.event;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.event.dto.TicketEventResponse;
import com.ticketdesk.user.User;

@RestController
@RequestMapping("/api/tickets/{ticketId}/events")
public class TicketEventController {

    private final CurrentUser currentUser;
    private final TicketEventService eventos;

    public TicketEventController(CurrentUser currentUser, TicketEventService eventos) {
        this.currentUser = currentUser;
        this.eventos = eventos;
    }

    @GetMapping
    public List<TicketEventResponse> history(@PathVariable Long ticketId) {
        User actor = currentUser.get();
        return eventos.history(ticketId, actor);
    }
}
