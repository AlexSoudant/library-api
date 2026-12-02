package com.example.library.author;

import com.example.library.common.web.Versioned;

/** Conversions explicites entité ↔ DTO : les entités ne sortent jamais de la couche service. */
final class AuthorMapper {

  private AuthorMapper() {}

  static AuthorResponse toResponse(Author author) {
    return new AuthorResponse(
        author.getId(),
        author.getFirstName(),
        author.getLastName(),
        author.getBirthDate(),
        author.getCreatedAt(),
        author.getUpdatedAt());
  }

  static Versioned<AuthorResponse> toVersioned(Author author) {
    return new Versioned<>(toResponse(author), author.getVersion());
  }

  static AuthorRequest toRequest(Author author) {
    return new AuthorRequest(author.getFirstName(), author.getLastName(), author.getBirthDate());
  }

  static void apply(AuthorRequest request, Author author) {
    author.setFirstName(request.firstName());
    author.setLastName(request.lastName());
    author.setBirthDate(request.birthDate());
  }
}
