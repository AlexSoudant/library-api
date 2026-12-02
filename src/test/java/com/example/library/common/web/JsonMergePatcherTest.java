package com.example.library.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.library.book.BookRequest;
import com.example.library.common.error.InvalidPatchException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class JsonMergePatcherTest {

  private static final UUID AUTHOR_ID = UUID.randomUUID();
  private static final BookRequest CURRENT =
      new BookRequest("Dune", "9780441013593", 1965, AUTHOR_ID);

  private final JsonMapper jsonMapper = JsonMapper.builder().build();
  private final JsonMergePatcher patcher =
      new JsonMergePatcher(jsonMapper, Validation.buildDefaultValidatorFactory().getValidator());

  @Test
  void replacesOnlyTheFieldsPresentInThePatch() {
    BookRequest result =
        patcher.apply(CURRENT, json("{\"title\": \"Dune Messiah\"}"), BookRequest.class);

    assertThat(result).isEqualTo(new BookRequest("Dune Messiah", "9780441013593", 1965, AUTHOR_ID));
  }

  @Test
  void nullRemovesAnOptionalValue() {
    BookRequest result =
        patcher.apply(CURRENT, json("{\"publicationYear\": null}"), BookRequest.class);

    assertThat(result.publicationYear()).isNull();
  }

  @Test
  void resultIsValidatedLikeAPut() {
    assertThatThrownBy(() ->
            patcher.apply(CURRENT, json("{\"title\": null, \"isbn\": \"123\"}"), BookRequest.class))
        .isInstanceOfSatisfying(
            ConstraintViolationException.class,
            e ->
                assertThat(e.getConstraintViolations())
                    .extracting(v -> v.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("title", "isbn"));
  }

  @Test
  void rejectsAPatchThatIsNotAnObject() {
    assertThatThrownBy(() -> patcher.apply(CURRENT, json("[\"title\"]"), BookRequest.class))
        .isInstanceOf(InvalidPatchException.class);
  }

  @Test
  void rejectsAValueOfTheWrongType() {
    assertThatThrownBy(() ->
            patcher.apply(CURRENT, json("{\"publicationYear\": \"soon\"}"), BookRequest.class))
        .isInstanceOf(InvalidPatchException.class);
  }

  private JsonNode json(String content) {
    return jsonMapper.readTree(content);
  }
}
