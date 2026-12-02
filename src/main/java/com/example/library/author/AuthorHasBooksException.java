package com.example.library.author;

import com.example.library.common.error.ApiException;
import com.example.library.common.error.ProblemType;
import java.util.Map;
import java.util.UUID;

public class AuthorHasBooksException extends ApiException {

  public AuthorHasBooksException(UUID authorId, long bookCount) {
    super(
        ProblemType.AUTHOR_HAS_BOOKS,
        "Author '%s' still has %d book(s): delete or reassign them first"
            .formatted(authorId, bookCount),
        Map.of("bookCount", bookCount));
  }
}
