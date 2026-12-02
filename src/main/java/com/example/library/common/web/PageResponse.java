package com.example.library.common.web;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * Enveloppe de pagination stable, au même format que le {@code PagedModel} de Spring Data.
 *
 * <p>On ne sérialise jamais directement un {@link Page} : sa structure JSON est un détail
 * d'implémentation qui peut changer d'une version de Spring Data à l'autre.
 */
public record PageResponse<T>(List<T> content, PageMetadata page) {

  public record PageMetadata(int size, int number, long totalElements, int totalPages) {}

  public static <T> PageResponse<T> of(Page<T> page) {
    return new PageResponse<>(
        page.getContent(),
        new PageMetadata(
            page.getSize(), page.getNumber(), page.getTotalElements(), page.getTotalPages()));
  }
}
