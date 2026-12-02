package com.example.library.common.error;

/** Une erreur de validation sur un champ, exposée dans la propriété {@code errors}. */
public record ValidationError(String field, String message) {}
