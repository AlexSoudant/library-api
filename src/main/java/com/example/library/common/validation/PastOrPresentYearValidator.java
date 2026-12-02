package com.example.library.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Clock;
import java.time.Year;

public class PastOrPresentYearValidator implements ConstraintValidator<PastOrPresentYear, Integer> {

  @Override
  public boolean isValid(Integer value, ConstraintValidatorContext context) {
    if (value == null) {
      return true;
    }
    // Utilise l'horloge de Bean Validation, que l'on peut fixer dans les tests si besoin.
    Clock clock = context.getClockProvider().getClock();
    return value <= Year.now(clock).getValue();
  }
}
