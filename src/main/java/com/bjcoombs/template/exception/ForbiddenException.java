package com.bjcoombs.template.exception;

public class ForbiddenException extends RuntimeException {

  public ForbiddenException(final String message) {
    super(message);
  }
}
