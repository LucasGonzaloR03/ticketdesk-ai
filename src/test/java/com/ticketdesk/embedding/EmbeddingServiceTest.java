package com.ticketdesk.embedding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.ticketdesk.common.ApiException;
import com.ticketdesk.common.CurrentUser;
import com.ticketdesk.embedding.dto.DuplicateResponse;
import com.ticketdesk.ticket.Category;
import com.ticketdesk.ticket.Priority;
import com.ticketdesk.ticket.Ticket;
import com.ticketdesk.ticket.TicketStatus;
import com.ticketdesk.user.Role;
import com.ticketdesk.user.User;

@ExtendWith(MockitoExtension.class)
class EmbeddingServiceTest {

    @Mock
    private EmbeddingProvider provider;
    @Mock
    private EmbeddingRepository repository;

    private EmbeddingService service;

    @BeforeEach
    void setUp() {
        service = new EmbeddingService(provider, repository, new CurrentUser());
    }

    @Test
    void indexarUsaTituloDuplicadoYHaceUpsert() {
        float[] vector = new float[384];
        vector[0] = 1.0f;
        when(provider.embed("No puedo pagar\nNo puedo pagar\nError 500 al confirmar"))
                .thenReturn(vector);

        service.indexar(ticket());

        verify(repository).upsert(9L, vector);
    }

    @Test
    void duplicadosMapeaFilasYRedondeaLaSimilitud() {
        when(provider.embed(anyString())).thenReturn(new float[384]);
        when(repository.findSimilar(any(float[].class), eq(9L), eq(5), eq(0.8)))
                .thenReturn(List.of(new DuplicateRow(
                        7L, "Error al pagar con tarjeta", "OPEN", "HIGH", "BILLING", 0.812345)));

        List<DuplicateResponse> resultados = service.duplicados(ticket(), agente(), 5, 0.8);

        assertEquals(1, resultados.size());
        assertEquals(7L, resultados.get(0).id());
        assertEquals(TicketStatus.OPEN, resultados.get(0).status());
        assertEquals(Priority.HIGH, resultados.get(0).priority());
        assertEquals(Category.BILLING, resultados.get(0).category());
        assertEquals(0.8123, resultados.get(0).similitud());
    }

    @Test
    void unaCategoriaNulaSeMantieneNula() {
        when(provider.embed(anyString())).thenReturn(new float[384]);
        when(repository.findSimilar(any(float[].class), eq(9L), eq(5), eq(0.8)))
                .thenReturn(List.of(new DuplicateRow(
                        8L, "Consulta general", "OPEN", "MEDIUM", null, 0.9)));

        List<DuplicateResponse> resultados = service.duplicados(ticket(), agente(), 5, 0.8);

        assertNull(resultados.get(0).category());
    }

    @Test
    void unClienteNoPuedeBuscarDuplicados() {
        User cliente = new User();
        cliente.setId(4L);
        cliente.setRole(Role.CLIENT);

        ApiException error = assertThrows(ApiException.class,
                () -> service.duplicados(ticket(), cliente, 5, 0.8));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verifyNoInteractions(provider, repository);
    }

    @Test
    void validaLosParametrosDeLaBusqueda() {
        assertThrows(ApiException.class, () -> service.duplicados(ticket(), agente(), 0, 0.8));
        assertThrows(ApiException.class, () -> service.duplicados(ticket(), agente(), 5, 1.1));

        verifyNoInteractions(provider, repository);
    }

    private User agente() {
        User user = new User();
        user.setId(2L);
        user.setRole(Role.AGENT);
        return user;
    }

    private Ticket ticket() {
        Ticket ticket = new Ticket();
        ticket.setId(9L);
        ticket.setTitulo("No puedo pagar");
        ticket.setDescripcion("Error 500 al confirmar");
        ticket.setStatus(TicketStatus.OPEN);
        return ticket;
    }
}
