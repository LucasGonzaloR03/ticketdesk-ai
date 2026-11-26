package com.ticketdesk.embedding;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Acceso directo a pgvector. Usamos JDBC en lugar de JPA porque el operador
 * de distancia coseno (<=>) y el tipo vector no son portables de Hibernate.
 */
@Repository
public class EmbeddingRepository {

    private static final String UPSERT = """
            INSERT INTO ticket_embeddings (ticket_id, embedding)
            VALUES (?, CAST(? AS vector))
            ON CONFLICT (ticket_id) DO UPDATE SET embedding = EXCLUDED.embedding
            """;

    private static final String SIMILARES = """
            SELECT id, titulo, status, priority, category, similarity
            FROM (
                SELECT t.id, t.titulo, t.status, t.priority, t.category,
                       1 - (e.embedding <=> CAST(? AS vector)) AS similarity
                FROM ticket_embeddings e
                JOIN tickets t ON t.id = e.ticket_id
                WHERE e.ticket_id <> ?
            ) candidatos
            WHERE similarity >= ?
            ORDER BY similarity DESC, id ASC
            LIMIT ?
            """;

    private final JdbcTemplate jdbc;

    public EmbeddingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void upsert(long ticketId, float[] vector) {
        jdbc.update(UPSERT, ticketId, vectorLiteral(vector));
    }

    public List<DuplicateRow> findSimilar(float[] vector, long excludeTicketId,
            int limit, double minSimilarity) {
        return jdbc.query(SIMILARES,
                (rs, fila) -> map(rs),
                vectorLiteral(vector), excludeTicketId, minSimilarity, limit);
    }

    private DuplicateRow map(ResultSet rs) throws SQLException {
        String category = rs.getString("category");
        return new DuplicateRow(
                rs.getLong("id"),
                rs.getString("titulo"),
                rs.getString("status"),
                rs.getString("priority"),
                category,
                rs.getDouble("similarity"));
    }

    /** pgvector espera el formato '[0.123,0.456,...]' con punto decimal. */
    private String vectorLiteral(float[] vector) {
        StringJoiner joiner = new StringJoiner(",", "[", "]");
        for (float valor : vector) {
            joiner.add(String.format(Locale.ROOT, "%.6f", valor));
        }
        return joiner.toString();
    }
}
