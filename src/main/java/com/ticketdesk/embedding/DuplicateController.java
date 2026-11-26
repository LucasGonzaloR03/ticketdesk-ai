package com.ticketdesk.embedding;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.embedding.dto.DuplicateResponse;
import com.ticketdesk.ticket.TicketService;

@RestController
@RequestMapping("/api/tickets/{id}/duplicates")
public class DuplicateController {

    private final CurrentUser currentUser;
    private final TicketService tickets;
    private final EmbeddingService embeddings;

    public DuplicateController(CurrentUser currentUser, TicketService tickets,
            EmbeddingService embeddings) {
        this.currentUser = currentUser;
        this.tickets = tickets;
        this.embeddings = embeddings;
    }

    @GetMapping
    public List<DuplicateResponse> duplicates(
            @PathVariable Long id,
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(defaultValue = "0.8") double minSimilarity) {
        var actor = currentUser.get();
        var ticket = tickets.buscarVisible(id, actor);
        return embeddings.duplicados(ticket, actor, limit, minSimilarity);
    }
}
