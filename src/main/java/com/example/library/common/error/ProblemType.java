package com.example.library.common.error;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/**
 * Catalogue des erreurs métier exposées par l'API (RFC 9457).
 *
 * <p>Chaque type a une URI stable ({@code type}) et un {@code code} lisible par machine : ce sont
 * eux, et non le message, que les clients doivent utiliser pour réagir à une erreur.
 */
public enum ProblemType {
  RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "resource-not-found", "Resource not found"),
  REFERENCED_RESOURCE_NOT_FOUND(
      HttpStatusCode.valueOf(422),
      "referenced-resource-not-found",
      "Referenced resource not found"),
  VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "validation-error", "Validation failed"),
  MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "malformed-request", "Malformed request"),
  INVALID_PARAMETER(HttpStatus.BAD_REQUEST, "invalid-parameter", "Invalid parameter"),
  INVALID_SORT(HttpStatus.BAD_REQUEST, "invalid-sort", "Invalid sort"),
  ISBN_ALREADY_EXISTS(HttpStatus.CONFLICT, "isbn-already-exists", "ISBN already exists"),
  AUTHOR_HAS_BOOKS(HttpStatus.CONFLICT, "author-has-books", "Author still has books"),
  CONCURRENT_MODIFICATION(
      HttpStatus.CONFLICT, "concurrent-modification", "Concurrent modification"),
  DATA_CONFLICT(HttpStatus.CONFLICT, "data-conflict", "Data conflict"),
  VERSION_MISMATCH(HttpStatus.PRECONDITION_FAILED, "version-mismatch", "Version mismatch"),
  INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Internal server error");

  public static final String BASE_URI = "https://example.com/problems/";

  private final HttpStatusCode status;
  private final String code;
  private final String title;

  ProblemType(HttpStatusCode status, String code, String title) {
    this.status = status;
    this.code = code;
    this.title = title;
  }

  public HttpStatusCode status() {
    return status;
  }

  public String code() {
    return code;
  }

  public String title() {
    return title;
  }

  public URI uri() {
    return uriFor(code);
  }

  public static URI uriFor(String code) {
    return URI.create(BASE_URI + code);
  }
}
