package com.example.library.book;

import com.example.library.author.Author;
import com.example.library.common.web.Versioned;

/** Conversions explicites entité ↔ DTO : les entités ne sortent jamais de la couche service. */
final class BookMapper {

  private BookMapper() {}

  static BookResponse toResponse(Book book) {
    Author author = book.getAuthor();
    return new BookResponse(
        book.getId(),
        book.getTitle(),
        book.getIsbn(),
        book.getPublicationYear(),
        new BookResponse.AuthorSummary(author.getId(), author.getFullName()),
        book.getCreatedAt(),
        book.getUpdatedAt());
  }

  static Versioned<BookResponse> toVersioned(Book book) {
    return new Versioned<>(toResponse(book), book.getVersion());
  }

  static BookRequest toRequest(Book book) {
    return new BookRequest(
        book.getTitle(), book.getIsbn(), book.getPublicationYear(), book.getAuthor().getId());
  }
}
