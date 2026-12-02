package com.example.library.support;

import com.example.library.author.Author;
import com.example.library.book.Book;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

/** Entités « comme persistées » (id, version, dates) pour les tests unitaires sans base. */
public final class TestEntities {

  public static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

  private TestEntities() {}

  public static Author author(String firstName, String lastName) {
    return persisted(new Author(firstName, lastName, LocalDate.of(1920, 10, 8)), 0L);
  }

  public static Book book(String title, String isbn, Author author) {
    return persisted(new Book(title, isbn, 1965, author), 0L);
  }

  public static <T> T withVersion(T entity, long version) {
    ReflectionTestUtils.setField(entity, "version", version);
    return entity;
  }

  private static <T> T persisted(T entity, long version) {
    ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
    ReflectionTestUtils.setField(entity, "createdAt", NOW);
    ReflectionTestUtils.setField(entity, "updatedAt", NOW);
    return withVersion(entity, version);
  }
}
