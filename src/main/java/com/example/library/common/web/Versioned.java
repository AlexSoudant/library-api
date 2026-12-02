package com.example.library.common.web;

/** Une représentation accompagnée de sa version, que le contrôleur expose en ETag. */
public record Versioned<T>(T body, long version) {

  public String eTag() {
    return ETags.of(version);
  }
}
