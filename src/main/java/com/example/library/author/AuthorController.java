package com.example.library.author;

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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tools.jackson.databind.JsonNode;

@Tag(name = "Authors")
@RestController
@RequestMapping("/api/v1/authors")
@RequiredArgsConstructor
public class AuthorController {

  private static final SortableProperties SORTABLE =
      SortableProperties.of("lastName", "firstName", "birthDate", "createdAt");

  private final AuthorService authorService;

  @Operation(summary = "Search authors (paginated)")
  @GetMapping
  public PageResponse<AuthorResponse> search(
      @ParameterObject AuthorFilter filter,
      @ParameterObject @PageableDefault(size = 20, sort = "lastName") Pageable pageable) {
    SORTABLE.check(pageable.getSort());
    return PageResponse.of(authorService.search(filter, pageable));
  }

  @Operation(summary = "Get an author")
  @GetMapping("/{id}")
  public ResponseEntity<AuthorResponse> get(@PathVariable UUID id) {
    Versioned<AuthorResponse> author = authorService.get(id);
    // Avec un ETag, Spring répond automatiquement 304 si If-None-Match correspond.
    return ResponseEntity.ok().eTag(author.eTag()).body(author.body());
  }

  @Operation(summary = "Create an author")
  @PostMapping
  public ResponseEntity<AuthorResponse> create(@Valid @RequestBody AuthorRequest request) {
    Versioned<AuthorResponse> created = authorService.create(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.body().id())
            .toUri();
    return ResponseEntity.created(location).eTag(created.eTag()).body(created.body());
  }

  @Operation(summary = "Replace an author")
  @PutMapping("/{id}")
  public ResponseEntity<AuthorResponse> replace(
      @PathVariable UUID id,
      @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
      @Valid @RequestBody AuthorRequest request) {
    Versioned<AuthorResponse> updated =
        authorService.replace(id, request, ETags.parseIfMatch(ifMatch));
    return ResponseEntity.ok().eTag(updated.eTag()).body(updated.body());
  }

  @Operation(summary = "Partially update an author (JSON Merge Patch, RFC 7396)")
  @PatchMapping(path = "/{id}", consumes = MediaTypes.MERGE_PATCH_JSON)
  public ResponseEntity<AuthorResponse> patch(
      @PathVariable UUID id,
      @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch,
      @RequestBody JsonNode patch) {
    Versioned<AuthorResponse> updated = authorService.patch(id, patch, ETags.parseIfMatch(ifMatch));
    return ResponseEntity.ok().eTag(updated.eTag()).body(updated.body());
  }

  @Operation(summary = "Delete an author without books")
  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(
      @PathVariable UUID id,
      @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) @Nullable String ifMatch) {
    authorService.delete(id, ETags.parseIfMatch(ifMatch));
  }
}
