package com.example.library.author;

import org.jspecify.annotations.Nullable;

/**
 * Critères de recherche d'auteurs, liés depuis les paramètres de requête ({@code ?name=...}).
 *
 * @param name texte recherché dans le prénom ou le nom, sans tenir compte de la casse
 */
public record AuthorFilter(@Nullable String name) {}
