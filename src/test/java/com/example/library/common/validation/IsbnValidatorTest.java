package com.example.library.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class IsbnValidatorTest {

  private final IsbnValidator validator = new IsbnValidator();

  @ParameterizedTest
  @ValueSource(strings = {"9780306406157", "9782070368228", "9780441013593", "9780547928227"})
  void acceptsValidIsbn13(String isbn) {
    assertThat(validator.isValid(isbn, null)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "9780306406158", // mauvaise clé de contrôle
        "978-0306406157", // séparateurs non acceptés
        "0306406152", // ISBN-10
        "1234567890128", // préfixe autre que 978/979
        "97803064061a7",
        ""
      })
  void rejectsInvalidIsbn(String isbn) {
    assertThat(validator.isValid(isbn, null)).isFalse();
  }

  @Test
  void nullIsLeftToNotBlank() {
    assertThat(validator.isValid(null, null)).isTrue();
  }
}
