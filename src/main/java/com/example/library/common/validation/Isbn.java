package com.example.library.common.validation;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.RECORD_COMPONENT;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * ISBN-13 valide : 13 chiffres sans séparateur, préfixe 978 ou 979, clé de contrôle correcte.
 *
 * <p>{@code null} est considéré valide : combiner avec {@code @NotBlank} si le champ est requis.
 */
@Documented
@Constraint(validatedBy = IsbnValidator.class)
@Target({FIELD, PARAMETER, RECORD_COMPONENT})
@Retention(RUNTIME)
public @interface Isbn {

  String message() default "must be a valid ISBN-13 (13 digits, no hyphens)";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
