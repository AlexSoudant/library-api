package com.example.library.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

public class IsbnValidator implements ConstraintValidator<Isbn, String> {

  private static final Pattern ISBN_13 = Pattern.compile("97[89]\\d{10}");

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    return value == null || isValidIsbn13(value);
  }

  /** Les 12 premiers chiffres sont pondérés 1, 3, 1, 3... ; la clé complète la somme à 10. */
  static boolean isValidIsbn13(String value) {
    if (!ISBN_13.matcher(value).matches()) {
      return false;
    }
    int sum = 0;
    for (int i = 0; i < 12; i++) {
      int digit = value.charAt(i) - '0';
      sum += (i % 2 == 0) ? digit : digit * 3;
    }
    int checkDigit = (10 - sum % 10) % 10;
    return checkDigit == value.charAt(12) - '0';
  }
}
