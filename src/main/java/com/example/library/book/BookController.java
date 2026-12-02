package com.example.library.book;

import com.example.library.common.web.ETags;
import com.example.library.common.web.MediaTypes;
import com.example.library.common.web.PageResponse;
import com.example.library.common.web.SortableProperties;
import com.example.library.common.web.Versioned;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tools.jackson.databind.JsonNode;

@Tag(name = "Books")
@RestController
@RequiredArgsConstructor
public class BookController {

  static final String BOOKS = "/api/v1/books";
  private static final SortableProperties SORTABLE =
      SortableProperties.of("title", "isbn", "publicationYear", "createdAt");

  private final BookService bookService;

  @Operation(summary = "Search books (paginated)")
  @GetMapping(BOOKS)
  public PageResponse<BookResponse> search(
      @ParameterObject BookFilter filter,
      @ParameterObject @PageableDefault(size = 20, sort = "title") Pageable pageable) {
    SORTABLE.check(pageable.getSort());
    return PageResponse.of(bookService.search(filter, pageable));
  }

  @Operation(summary = "List the books of an author (paginated, read-only)")
  @GetMapping("/api/v1/authors/{authorId}/books")
  public PageResponse<BookResponse> findByAuthor(
      @PathVariable UUID authorId,
      @ParameterObject @PageableDefault(size = 20, sort = "title") Pageable pageable) {
    SORTABLE.check(pageable.getSort());
    return PageResponse.of(bookService.findByAuthor(authorId, pageable));
  }

  @Operation(summary = "Get a book")
  @GetMapping(BOOKS + "/{id}")
  public ResponseEntity<BookResponse> get(@PathVariable UUID id) {
    Versioned<BookResponse> book = bookService.get(id);
    // Avec un ETag, Spring répond automatiquement 304 si If-None-Match correspond.
    return ResponseEntity.ok().eTag(book.eTag()).body(book.body());
  }

  @Operation(summary = "Create a book")
  @PostMapping(BOOKS)
  public ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request) {
    Versioned<BookResponse> created = bookService.create(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.body().id())
            .toUri();
    return ResponseEntity.created(location).eTag(created.eTag()).body(created.body());
  }

  @Operation(summary = "Replace a book")
  @PutMapping(BOOKS + "/{id}")
  public ResponseEntity<BookResponse> replace(
      @PathVariable UUID id,
      @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
      @Valid @RequestBody BookRequest request) {
    Versioned<BookResponse> updated = bookService.replace(id, request, ETags.parseIfMatch(ifMatch));
    return ResponseEntity.ok().eTag(updated.eTag()).body(updated.body());
  }

  @Operation(summary = "Partially update a book (JSON Merge Patch, RFC 7396)")
  @PatchMapping(path = BOOKS + "/{id}", consumes = MediaTypes.MERGE_PATCH_JSON)
  public ResponseEntity<BookResponse> patch(
      @PathVariable UUID id,
      @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
      @RequestBody JsonNode patch) {
    Versioned<BookResponse> updated = bookService.patch(id, patch, ETags.parseIfMatch(ifMatch));
    return ResponseEntity.ok().eTag(updated.eTag()).body(updated.body());
  }

  @Operation(summary = "Delete a book")
  @DeleteMapping(BOOKS + "/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(
      @PathVariable UUID id,
      @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch) {
    bookService.delete(id, ETags.parseIfMatch(ifMatch));
  }
}
