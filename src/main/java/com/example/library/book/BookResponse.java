package com.example.library.book;

import java.time.Instant;
import java.util.UUID;

public record BookResponse(
    UUID id,
    String title,
    String isbn,
    Integer publicationYear,
    AuthorSummary author,
    Instant createdAt,
    Instant updatedAt) {

  /** Résumé de l'auteur embarqué dans le livre : évite un second appel au client. */
  public record AuthorSummary(UUID id, String fullName) {}
}
