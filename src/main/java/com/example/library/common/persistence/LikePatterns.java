package com.example.library.common.persistence;

import java.util.Locale;

/** Construit des motifs LIKE « contient » en neutralisant les jokers saisis par l'utilisateur. */
public final class LikePatterns {

  public static final char ESCAPE = '\\';

  private LikePatterns() {}

  /** "50%_off" devient "%50\%\_off%" (en minuscules) : % et _ sont cherchés littéralement. */
  public static String containsIgnoringCase(String value) {
    String escaped =
        value
            .toLowerCase(Locale.ROOT)
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
    return "%" + escaped + "%";
  }
}
