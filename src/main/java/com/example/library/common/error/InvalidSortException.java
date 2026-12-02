package com.example.library.common.error;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class InvalidSortException extends ApiException {

  public InvalidSortException(String property, Set<String> allowed) {
    super(
        ProblemType.INVALID_SORT,
        "Sorting by '%s' is not supported".formatted(property),
        Map.of("property", property, "allowedProperties", new TreeSet<>(allowed)));
  }
}
