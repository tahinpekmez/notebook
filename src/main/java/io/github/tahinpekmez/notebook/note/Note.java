package io.github.tahinpekmez.notebook.note;

import java.time.Instant;

public record Note(long id, String title, String content, Instant createdAt) {
}
