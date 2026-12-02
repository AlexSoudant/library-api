package com.example.library.common.error;

public class InvalidPatchException extends ApiException {

  public InvalidPatchException(String detail) {
    super(ProblemType.MALFORMED_REQUEST, detail);
  }
}
