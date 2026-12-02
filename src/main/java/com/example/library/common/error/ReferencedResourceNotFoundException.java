package com.example.library.common.error;

import java.util.Map;
import java.util.UUID;

/**
 * Une ressource référencée dans le corps de la requête n'existe pas (ex. {@code authorId}).
 *
 * <p>422 et non 404 : l'URL appelée existe bien, c'est le contenu envoyé qui est incohérent.
 */
public class ReferencedResourceNotFoundException extends ApiException {

  public ReferencedResourceNotFoundException(String field, String resource, UUID id) {
    super(
        ProblemType.REFERENCED_RESOURCE_NOT_FOUND,
        "%s with id '%s' referenced by '%s' was not found".formatted(resource, id, field),
        Map.of("field", field, "id", id));
  }
}
