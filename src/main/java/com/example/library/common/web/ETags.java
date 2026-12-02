package com.example.library.common.web;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Conversion entre la version JPA d'une ressource et son ETag HTTP ({@code "3"}).
 *
 * <p>If-Match est optionnel dans cette API : absent (ou {@code *}), aucune vérification n'est faite
 * ; présent, il doit correspondre à la version courante, sinon la requête échoue en 412.
 */
public final class ETags {

  /** Version qui ne correspond à aucune ressource : utilisée pour un If-Match illisible. */
  static final long UNMATCHABLE_VERSION = -1L;

  private ETags() {}

  public static String of(long version) {
    return "\"" + version + "\"";
  }

  /**
   * Lit l'en-tête If-Match. Seul un ETag fort unique est reconnu ; une valeur illisible, un ETag
   * faible (W/) ou une liste ne peuvent pas correspondre et mènent donc à un 412.
   */
  public static Optional<Long> parseIfMatch(@Nullable String header) {
    if (header == null || header.isBlank() || header.trim().equals("*")) {
      return Optional.empty();
    }
    String value = header.trim();
    if (value.length() < 3 || !value.startsWith("\"") || !value.endsWith("\"")) {
      return Optional.of(UNMATCHABLE_VERSION);
    }
    try {
      return Optional.of(Long.parseLong(value.substring(1, value.length() - 1)));
    } catch (NumberFormatException e) {
      return Optional.of(UNMATCHABLE_VERSION);
    }
  }
}
