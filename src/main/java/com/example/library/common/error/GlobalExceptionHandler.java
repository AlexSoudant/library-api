package com.example.library.common.error;

import com.example.library.common.web.RequestIdFilter;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Point unique de traduction des exceptions en rÃ©ponses RFC 9457 ({@code
 * application/problem+json}).
 *
 * <p>Toutes les rÃ©ponses d'erreur ont la mÃªme forme : {@code type} (URI stable), {@code title},
 * {@code status}, {@code detail}, {@code instance}, plus les extensions {@code code} et {@code
 * requestId}. Les erreurs standard de Spring MVC (405, 406, 415, URL inconnue...) sont produites
 * par {@link ResponseEntityExceptionHandler} et enrichies au mÃªme format dans {@link
 * #handleExceptionInternal}.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final URI ABOUT_BLANK = URI.create("about:blank");

  @ExceptionHandler(ApiException.class)
  @Nullable ResponseEntity<Object> handleApiException(ApiException ex, WebRequest request) {
    ProblemDetail problem = problemOf(ex.getType(), ex.getMessage());
    ex.getProperties().forEach(problem::setProperty);
    return respond(ex, problem, request);
  }

  /** Validation programmatique (par exemple le rÃ©sultat d'un PATCH aprÃ¨s fusion). */
  @ExceptionHandler(ConstraintViolationException.class)
  @Nullable ResponseEntity<Object> handleConstraintViolation(
      ConstraintViolationException ex, WebRequest request) {
    List<ValidationError> errors =
        ex.getConstraintViolations().stream()
            .map(GlobalExceptionHandler::toValidationError)
            .sorted(Comparator.comparing(ValidationError::field))
            .toList();
    return respond(ex, validationProblem(errors), request);
  }

  /** Deux Ã©critures simultanÃ©es sur la mÃªme ressource : la seconde Ã©choue au flush. */
  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  @Nullable ResponseEntity<Object> handleOptimisticLock(
      ObjectOptimisticLockingFailureException ex, WebRequest request) {
    log.info("Concurrent modification detected: {}", ex.getMessage());
    return respond(
        ex,
        problemOf(
            ProblemType.CONCURRENT_MODIFICATION,
            "The resource was modified concurrently, retry with its latest version"),
        request);
  }

  /**
   * Filet de sÃ©curitÃ© : les conflits connus (ISBN...) sont dÃ©tectÃ©s avant, dans les services.
   */
  @ExceptionHandler(DataIntegrityViolationException.class)
  @Nullable ResponseEntity<Object> handleDataIntegrityViolation(
      DataIntegrityViolationException ex, WebRequest request) {
    log.warn("Data integrity violation", ex);
    return respond(
        ex,
        problemOf(ProblemType.DATA_CONFLICT, "The request conflicts with existing data"),
        request);
  }

  @ExceptionHandler(PropertyReferenceException.class)
  @Nullable ResponseEntity<Object> handlePropertyReference(
      PropertyReferenceException ex, WebRequest request) {
    return respond(
        ex,
        problemOf(
            ProblemType.INVALID_SORT, "Unknown property '%s'".formatted(ex.getPropertyName())),
        request);
  }

  /** Dernier recours : on journalise tout, mais on n'expose jamais la stacktrace au client. */
  @ExceptionHandler(Exception.class)
  @Nullable ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
    log.error("Unexpected error", ex);
    return respond(
        ex, problemOf(ProblemType.INTERNAL_ERROR, "An unexpected error occurred"), request);
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<ValidationError> errors =
        Stream.concat(
                ex.getBindingResult().getFieldErrors().stream()
                    .map(error -> new ValidationError(error.getField(), error.getDefaultMessage())),
                ex.getBindingResult().getGlobalErrors().stream()
                    .map(error ->
                        new ValidationError(error.getObjectName(), error.getDefaultMessage())))
            .sorted(Comparator.comparing(ValidationError::field))
            .toList();
    return handleExceptionInternal(ex, validationProblem(errors), headers, status, request);
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    // Le message du parseur peut rÃ©vÃ©ler des dÃ©tails internes : il reste dans les logs.
    log.debug("Unreadable request body", ex);
    ProblemDetail problem =
        problemOf(ProblemType.MALFORMED_REQUEST, "Request body is missing or malformed");
    return handleExceptionInternal(ex, problem, headers, status, request);
  }

  @Override
  protected @Nullable ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    String name =
        ex instanceof MethodArgumentTypeMismatchException mismatch
            ? mismatch.getName()
            : ex.getPropertyName();
    ProblemDetail problem =
        problemOf(
            ProblemType.INVALID_PARAMETER, "Parameter '%s' has an invalid value".formatted(name));
    problem.setProperty("parameter", name);
    return handleExceptionInternal(ex, problem, headers, status, request);
  }

  /** Toutes les rÃ©ponses d'erreur passent par ici : on y ajoute les champs communs. */
  @Override
  protected @Nullable ResponseEntity<Object> handleExceptionInternal(
      Exception ex,
      @Nullable Object body,
      HttpHeaders headers,
      HttpStatusCode statusCode,
      WebRequest request) {
    Object resolvedBody = body;
    if (resolvedBody == null && ex instanceof ErrorResponse errorResponse) {
      resolvedBody =
          errorResponse.updateAndGetBody(getMessageSource(), LocaleContextHolder.getLocale());
    }
    if (resolvedBody instanceof ProblemDetail problem) {
      enrich(problem, statusCode, request);
    }
    return super.handleExceptionInternal(ex, resolvedBody, headers, statusCode, request);
  }

  private @Nullable ResponseEntity<Object> respond(
      Exception ex, ProblemDetail problem, WebRequest request) {
    return handleExceptionInternal(
        ex, problem, new HttpHeaders(), HttpStatusCode.valueOf(problem.getStatus()), request);
  }

  private static ProblemDetail problemOf(ProblemType type, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(type.status(), detail);
    problem.setType(type.uri());
    problem.setTitle(type.title());
    problem.setProperty("code", type.code());
    return problem;
  }

  private static ProblemDetail validationProblem(List<ValidationError> errors) {
    ProblemDetail problem =
        problemOf(
            ProblemType.VALIDATION_ERROR,
            "Request validation failed on %d field(s)".formatted(errors.size()));
    problem.setProperty("errors", errors);
    return problem;
  }

  private static ValidationError toValidationError(ConstraintViolation<?> violation) {
    return new ValidationError(violation.getPropertyPath().toString(), violation.getMessage());
  }

  private static void enrich(ProblemDetail problem, HttpStatusCode status, WebRequest request) {
    if (problem.getType() == null || ABOUT_BLANK.equals(problem.getType())) {
      // Erreur standard de Spring MVC : on lui donne quand mÃªme un type et un code stables.
      String code = genericCode(status);
      problem.setType(ProblemType.uriFor(code));
      problem.setProperty("code", code);
    }
    if (problem.getInstance() == null && request instanceof ServletWebRequest servletRequest) {
      problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
    }
    String requestId = MDC.get(RequestIdFilter.MDC_KEY);
    if (requestId != null) {
      problem.setProperty("requestId", requestId);
    }
  }

  /** 405 donne "method-not-allowed", 415 "unsupported-media-type", etc. */
  private static String genericCode(HttpStatusCode status) {
    HttpStatus known = HttpStatus.resolve(status.value());
    return known != null
        ? known.name().toLowerCase(Locale.ROOT).replace('_', '-')
        : "http-" + status.value();
  }
}
