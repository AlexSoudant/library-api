package com.example.library.common.error;

import java.util.Map;
import java.util.UUID;

public class ResourceNotFoundException extends ApiException {

  public ResourceNotFoundException(String resource, UUID id) {
    super(
        ProblemType.RESOURCE_NOT_FOUND,
        "%s with id '%s' was not found".formatted(resource, id),
        Map.of("resource", resource, "id", id));
  }
}
