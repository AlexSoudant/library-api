package com.example.library.book;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Critères de recherche de livres, liés depuis les paramètres de requête. Tous sont optionnels et
 * se combinent (ET logique).
 *
 * @param title texte contenu dans le titre, sans tenir compte de la casse
 * @param authorId identifiant de l'auteur
 * @param publishedFrom année de publication minimale (incluse)
 * @param publishedTo année de publication maximale (incluse)
 */
public record BookFilter(
    @Nullable String title,
    @Nullable UUID authorId,
    @Nullable Integer publishedFrom,
    @Nullable Integer publishedTo) {

  public static BookFilter byAuthor(UUID authorId) {
    return new BookFilter(null, authorId, null, null);
  }
}
