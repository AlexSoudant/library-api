package com.example.library.book;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library.common.error.ResourceNotFoundException;
import com.example.library.common.web.Versioned;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Teste le contrat HTTP seul (codes, en-têtes, format des erreurs) : le service est simulé, aucune
 * base de données n'est démarrée.
 */
@WebMvcTest(BookController.class)
class BookControllerTest {

  private static final UUID BOOK_ID = UUID.fromString("0b0d8a7e-58a4-4c43-9d43-3c1f4a5d6e01");
  private static final UUID AUTHOR_ID = UUID.fromString("1c1e9b8f-69b5-4d54-8e54-4d2a5b6e7f02");
  private static final String VALID_BODY =
      """
      {"title": "Dune", "isbn": "9780441013593", "publicationYear": 1965, "authorId": "%s"}
      """
          .formatted(AUTHOR_ID);

  @Autowired private MockMvc mockMvc;
  @MockitoBean private BookService bookService;

  @Test
  void createReturns201WithLocationAndETag() throws Exception {
    given(bookService.create(any())).willReturn(new Versioned<>(dune(), 0));

    mockMvc
        .perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
        .andExpect(status().isCreated())
        .andExpect(header().string(HttpHeaders.LOCATION, endsWith("/api/v1/books/" + BOOK_ID)))
        .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
        .andExpect(jsonPath("$.id").value(BOOK_ID.toString()))
        .andExpect(jsonPath("$.author.fullName").value("Frank Herbert"));
  }

  @Test
  void createReturnsEveryInvalidFieldAsProblemDetails() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"\", \"isbn\": \"123\", \"publicationYear\": 3000}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("https://example.com/problems/validation-error"))
        .andExpect(jsonPath("$.code").value("validation-error"))
        .andExpect(jsonPath("$.instance").value("/api/v1/books"))
        .andExpect(jsonPath("$.errors", hasSize(4)))
        .andExpect(jsonPath("$.errors[0].field").value("authorId"))
        .andExpect(jsonPath("$.errors[1].field").value("isbn"))
        .andExpect(jsonPath("$.errors[2].field").value("publicationYear"))
        .andExpect(jsonPath("$.errors[3].field").value("title"));
    verifyNoInteractions(bookService);
  }

  @Test
  void malformedJsonIsRejectedWithoutLeakingParserDetails() throws Exception {
    mockMvc
        .perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content("{oops"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("malformed-request"))
        .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));
  }

  @Test
  void unknownBookReturns404WithTheRequestId() throws Exception {
    given(bookService.get(BOOK_ID)).willThrow(new ResourceNotFoundException("Book", BOOK_ID));

    mockMvc
        .perform(get("/api/v1/books/{id}", BOOK_ID).header("X-Request-Id", "test-123"))
        .andExpect(status().isNotFound())
        .andExpect(header().string("X-Request-Id", "test-123"))
        .andExpect(jsonPath("$.code").value("resource-not-found"))
        .andExpect(jsonPath("$.requestId").value("test-123"))
        .andExpect(jsonPath("$.status").value(404));
  }

  @Test
  void invalidUuidInPathIsA400() throws Exception {
    mockMvc
        .perform(get("/api/v1/books/not-a-uuid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("invalid-parameter"))
        .andExpect(jsonPath("$.parameter").value("id"));
  }

  @Test
  void sortingOnANonWhitelistedPropertyIsA400() throws Exception {
    mockMvc
        .perform(get("/api/v1/books").param("sort", "author.lastName,asc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("invalid-sort"));
    verifyNoInteractions(bookService);
  }

  @Test
  void ifMatchIsPassedToTheServiceAsAnExpectedVersion() throws Exception {
    given(bookService.replace(eq(BOOK_ID), any(), eq(Optional.of(3L))))
        .willReturn(new Versioned<>(dune(), 4));

    mockMvc
        .perform(
            put("/api/v1/books/{id}", BOOK_ID)
                .header(HttpHeaders.IF_MATCH, "\"3\"")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.ETAG, "\"4\""));
  }

  @Test
  void patchOnlyAcceptsMergePatchDocuments() throws Exception {
    mockMvc
        .perform(
            patch("/api/v1/books/{id}", BOOK_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"Dune\"}"))
        .andExpect(status().isUnsupportedMediaType())
        .andExpect(jsonPath("$.code").value("unsupported-media-type"));
  }

  @Test
  void deleteReturns204() throws Exception {
    mockMvc.perform(delete("/api/v1/books/{id}", BOOK_ID)).andExpect(status().isNoContent());

    verify(bookService).delete(BOOK_ID, Optional.empty());
  }

  private static BookResponse dune() {
    Instant now = Instant.parse("2026-01-15T10:00:00Z");
    return new BookResponse(
        BOOK_ID,
        "Dune",
        "9780441013593",
        1965,
        new BookResponse.AuthorSummary(AUTHOR_ID, "Frank Herbert"),
        now,
        now);
  }
}
