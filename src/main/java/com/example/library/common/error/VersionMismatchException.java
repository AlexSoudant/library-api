package com.example.library.common.error;

import java.util.Map;
import java.util.Optional;

/** La version attendue par le client (If-Match) ne correspond plus à la version courante. */
public class VersionMismatchException extends ApiException {

  public VersionMismatchException(long expected, long actual) {
    super(
        ProblemType.VERSION_MISMATCH,
        "The resource was modified: expected version %d but current version is %d"
            .formatted(expected, actual),
        Map.of("currentVersion", actual));
  }

  /** Ne fait rien si le client n'a pas fourni de version attendue (If-Match optionnel). */
  public static void check(Optional<Long> expected, long actual) {
    expected
        .filter(version -> version != actual)
        .ifPresent(version -> {
          throw new VersionMismatchException(version, actual);
        });
  }
}
