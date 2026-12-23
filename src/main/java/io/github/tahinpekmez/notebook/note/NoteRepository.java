package io.github.tahinpekmez.notebook.note;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class NoteRepository {

    private static final int MAX_RESULTS = 100;

    private final JdbcClient jdbcClient;

    public NoteRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Note create(String title, String content) {
        return jdbcClient.sql("""
                        INSERT INTO notes (title, content)
                        VALUES (:title, :content)
                        RETURNING id, title, content, created_at
                        """)
                .param("title", title)
                .param("content", content)
                .query(NoteRepository::mapRow)
                .single();
    }

    public List<Note> findLatest() {
        return jdbcClient.sql("""
                        SELECT id, title, content, created_at
                        FROM notes
                        ORDER BY id DESC
                        LIMIT :limit
                        """)
                .param("limit", MAX_RESULTS)
                .query(NoteRepository::mapRow)
                .list();
    }

    public Optional<Note> findById(long id) {
        return jdbcClient.sql("""
                        SELECT id, title, content, created_at
                        FROM notes
                        WHERE id = :id
                        """)
                .param("id", id)
                .query(NoteRepository::mapRow)
                .optional();
    }

    private static Note mapRow(ResultSet rs, int rowNumber) throws SQLException {
        return new Note(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("content"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }
}
