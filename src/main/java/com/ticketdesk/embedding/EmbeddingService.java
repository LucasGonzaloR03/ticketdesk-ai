package com.ticketdesk.embedding;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.embedding.dto.DuplicateResponse;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.ticket.TicketStatus;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

/**
 * Indexa tickets y busca similares. Sólo trabaja con vectores: la búsqueda se
 * hace en pgvector con distancia coseno, y el resultado se ordena por similitud.
 */
@Service
public class EmbeddingService {

    private final EmbeddingProvider provider;
    private final EmbeddingRepository repository;
    private final CurrentUser currentUser;

    public EmbeddingService(EmbeddingProvider provider, EmbeddingRepository repository,
            CurrentUser currentUser) {
        this.provider = provider;
        this.repository = repository;
        this.currentUser = currentUser;
    }

    /** Se llama al crear el ticket y cuando cambian su título o descripción. */
    public void indexar(Ticket ticket) {
        repository.upsert(ticket.getId(), vectorDe(ticket));
    }

    public List<DuplicateResponse> duplicados(Ticket ticket, User actor, int limit, double minSimilarity) {
        currentUser.requireRole(actor, Role.AGENT, Role.ADMIN);
        validarParametros(limit, minSimilarity);

        return repository.findSimilar(vectorDe(ticket), ticket.getId(), limit, minSimilarity).stream()
                .map(this::respuesta)
                .toList();
    }

    private void validarParametros(int limit, double minSimilarity) {
        if (limit < 1 || limit > 20) {
            throw ApiException.badRequest("El parámetro limit debe estar entre 1 y 20");
        }
        if (minSimilarity < 0 || minSimilarity > 1) {
            throw ApiException.badRequest("El parámetro minSimilarity debe estar entre 0 y 1");
        }
    }

    /**
     * El título se repite para que influya más que el cuerpo. El proveedor
     * local ignora mayúsculas, acentos y palabras de menos de tres letras.
     */
    private float[] vectorDe(Ticket ticket) {
        String texto = ticket.getTitulo() + "\n" + ticket.getTitulo() + "\n" + ticket.getDescripcion();
        return provider.embed(texto);
    }

    private DuplicateResponse respuesta(DuplicateRow fila) {
        Category category = fila.category() == null ? null : Category.valueOf(fila.category());
        return new DuplicateResponse(
                fila.id(),
                fila.titulo(),
                TicketStatus.valueOf(fila.status()),
                Priority.valueOf(fila.priority()),
                category,
                redondear(fila.similarity()));
    }

    private double redondear(double valor) {
        return Math.round(valor * 10000.0) / 10000.0;
    }
}
