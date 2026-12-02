package com.example.library.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ETagsTest {

  @Test
  void formatsVersionAsStrongETag() {
    assertThat(ETags.of(3)).isEqualTo("\"3\"");
  }

  @Test
  void readsStrongETag() {
    assertThat(ETags.parseIfMatch("\"3\"")).contains(3L);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"*", "  "})
  void absentOrWildcardMeansNoCheck(String header) {
    assertThat(ETags.parseIfMatch(header)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"3", "W/\"3\"", "\"abc\"", "\"1\", \"2\""})
  void unreadableValueNeverMatches(String header) {
    assertThat(ETags.parseIfMatch(header)).contains(ETags.UNMATCHABLE_VERSION);
  }
}
