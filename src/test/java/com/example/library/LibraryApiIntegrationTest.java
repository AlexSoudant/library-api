package com.example.library;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library.common.web.MediaTypes;
import com.example.library.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Scénarios complets à travers toutes les couches, sur un vrai PostgreSQL (embarqué). */
@IntegrationTest
class LibraryApiIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void cleanDatabase() {
    jdbcTemplate.execute("TRUNCATE TABLE book, author");
  }

  @Test
  void bookLifecycle() throws Exception {
    String authorId = createAuthor("Frank", "Herbert");
    String bookId = createBook("Dune", "9780441013593", authorId);

    // Lecture : ETag = version 0, puis 304 si le client a déjà cette version.
    mockMvc
        .perform(get("/api/v1/books/{id}", bookId))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
        .andExpect(jsonPath("$.author.fullName").value("Frank Herbert"));
    mockMvc
        .perform(get("/api/v1/books/{id}", bookId).header(HttpHeaders.IF_NONE_MATCH, "\"0\""))
        .andExpect(status().isNotModified());

    // PATCH avec la bonne version : accepté, la version passe à 1.
    mockMvc
        .perform(
            patch("/api/v1/books/{id}", bookId)
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaTypes.MERGE_PATCH_JSON)
                .content("{\"title\": \"Dune (40th anniversary)\", \"publicationYear\": null}"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
        .andExpect(jsonPath("$.title").value("Dune (40th anniversary)"))
        .andExpect(jsonPath("$.publicationYear").value(nullValue()))
        .andExpect(jsonPath("$.isbn").value("9780441013593"));

    // Même PATCH avec l'ancienne version : quelqu'un a modifié la ressource entre-temps.
    mockMvc
        .perform(
            patch("/api/v1/books/{id}", bookId)
                .header(HttpHeaders.IF_MATCH, "\"0\"")
                .contentType(MediaTypes.MERGE_PATCH_JSON)
                .content("{\"title\": \"Lost update\"}"))
        .andExpect(status().isPreconditionFailed())
        .andExpect(jsonPath("$.code").value("version-mismatch"))
        .andExpect(jsonPath("$.currentVersion").value(1));

    // PATCH qui rend la ressource invalide : mêmes règles qu'un PUT.
    mockMvc
        .perform(
            patch("/api/v1/books/{id}", bookId)
                .contentType(MediaTypes.MERGE_PATCH_JSON)
                .content("{\"title\": null}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("title"));

    mockMvc.perform(delete("/api/v1/books/{id}", bookId)).andExpect(status().isNoContent());
    mockMvc
        .perform(get("/api/v1/books/{id}", bookId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("resource-not-found"));
  }

  @Test
  void isbnMustBeUnique() throws Exception {
    String authorId = createAuthor("Frank", "Herbert");
    createBook("Dune", "9780441013593", authorId);

    mockMvc
        .perform(
            post("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Dune again", "9780441013593", authorId)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("isbn-already-exists"))
        .andExpect(jsonPath("$.isbn").value("9780441013593"));
  }

  @Test
  void bookMustReferenceAnExistingAuthor() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Dune", "9780441013593", "00000000-0000-0000-0000-000000000000")))
        .andExpect(status().is(422))
        .andExpect(jsonPath("$.code").value("referenced-resource-not-found"))
        .andExpect(jsonPath("$.field").value("authorId"));
  }

  @Test
  void anAuthorWithBooksCannotBeDeleted() throws Exception {
    String authorId = createAuthor("John Ronald Reuel", "Tolkien");
    String bookId = createBook("The Hobbit", "9780547928227", authorId);

    mockMvc
        .perform(delete("/api/v1/authors/{id}", authorId))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("author-has-books"))
        .andExpect(jsonPath("$.bookCount").value(1));

    mockMvc.perform(delete("/api/v1/books/{id}", bookId)).andExpect(status().isNoContent());
    mockMvc.perform(delete("/api/v1/authors/{id}", authorId)).andExpect(status().isNoContent());
  }

  @Test
  void booksOfAnAuthorArePaginated() throws Exception {
    String tolkien = createAuthor("John Ronald Reuel", "Tolkien");
    String herbert = createAuthor("Frank", "Herbert");
    createBook("The Hobbit", "9780547928227", tolkien);
    createBook("The Silmarillion", "9780306406157", tolkien);
    createBook("Dune", "9780441013593", herbert);

    mockMvc
        .perform(
            get("/api/v1/authors/{id}/books", tolkien)
                .param("size", "1")
                .param("sort", "title,desc"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].title").value("The Silmarillion"))
        .andExpect(jsonPath("$.page.totalElements").value(2))
        .andExpect(jsonPath("$.page.totalPages").value(2));

    mockMvc
        .perform(get("/api/v1/authors/{id}/books", "00000000-0000-0000-0000-000000000000"))
        .andExpect(status().isNotFound());
  }

  @Test
  void unknownRoutesAndMethodsAlsoAnswerWithProblemDetails() throws Exception {
    mockMvc
        .perform(get("/api/v1/nothing-here"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("not-found"));
    mockMvc
        .perform(post("/api/v1/authors/{id}", "00000000-0000-0000-0000-000000000000"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("method-not-allowed"));
  }

  private String createAuthor(String firstName, String lastName) throws Exception {
    String json =
        mockMvc
            .perform(
                post("/api/v1/authors")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"firstName\": \"%s\", \"lastName\": \"%s\"}"
                            .formatted(firstName, lastName)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(json, "$.id");
  }

  private String createBook(String title, String isbn, String authorId) throws Exception {
    String json =
        mockMvc
            .perform(
                post("/api/v1/books")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookJson(title, isbn, authorId)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(json, "$.id");
  }

  private static String bookJson(String title, String isbn, String authorId) {
    return """
    {"title": "%s", "isbn": "%s", "publicationYear": 1937, "authorId": "%s"}
    """
        .formatted(title, isbn, authorId);
  }
}
