package com.example.library.book;

import com.example.library.common.error.ApiException;
import com.example.library.common.error.ProblemType;
import java.util.Map;

public class IsbnAlreadyExistsException extends ApiException {

  public IsbnAlreadyExistsException(String isbn) {
    super(
        ProblemType.ISBN_ALREADY_EXISTS,
        "A book with ISBN '%s' already exists".formatted(isbn),
        Map.of("isbn", isbn));
  }
}
