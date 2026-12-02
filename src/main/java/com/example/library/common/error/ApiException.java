package com.example.library.common.error;

import java.util.Map;

/** Exception métier traduite en Problem Details par {@link GlobalExceptionHandler}. */
public abstract class ApiException extends RuntimeException {

  private final ProblemType type;
  private final Map<String, Object> properties;

  protected ApiException(ProblemType type, String detail) {
    this(type, detail, Map.of());
  }

  protected ApiException(ProblemType type, String detail, Map<String, Object> properties) {
    super(detail);
    this.type = type;
    this.properties = Map.copyOf(properties);
  }

  public ProblemType getType() {
    return type;
  }

  /** Propriétés d'extension ajoutées au Problem Details (ex. l'ISBN en conflit). */
  public Map<String, Object> getProperties() {
    return properties;
  }
}
