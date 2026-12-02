package com.example.library.common.web;

import com.example.library.common.error.InvalidSortException;
import java.util.Set;
import org.springframework.data.domain.Sort;

/**
 * Liste blanche des propriétés triables d'une ressource.
 *
 * <p>Sans elle, {@code ?sort=n'importe quoi} remonterait jusqu'à JPA : au mieux une erreur, au pire
 * un tri sur un champ interne (ou une relation) jamais prévu pour être exposé.
 */
public record SortableProperties(Set<String> allowed) {

  public static SortableProperties of(String... properties) {
    return new SortableProperties(Set.of(properties));
  }

  public void check(Sort sort) {
    for (Sort.Order order : sort) {
      if (!allowed.contains(order.getProperty())) {
        throw new InvalidSortException(order.getProperty(), allowed);
      }
    }
  }
}
