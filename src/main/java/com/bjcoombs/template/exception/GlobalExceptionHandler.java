package com.bjcoombs.template.exception;

import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<ErrorResponse> handleNotFound(final NotFoundException e) {
    return ResponseEntity.status(404).body(new ErrorResponse("not_found", e.getMessage()));
  }

  @ExceptionHandler(ValidationException.class)
  public ResponseEntity<ErrorResponse> handleValidation(final ValidationException e) {
    return ResponseEntity.status(422).body(new ErrorResponse("validation_error", e.getMessage()));
  }

  @ExceptionHandler(UnauthorizedException.class)
  public ResponseEntity<ErrorResponse> handleUnauthorized(final UnauthorizedException e) {
    return ResponseEntity.status(401).body(new ErrorResponse("unauthorized", e.getMessage()));
  }

  @ExceptionHandler(ForbiddenException.class)
  public ResponseEntity<ErrorResponse> handleForbidden(final ForbiddenException e) {
    return ResponseEntity.status(403).body(new ErrorResponse("forbidden", e.getMessage()));
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ErrorResponse> handleNoResource(final NoResourceFoundException e) {
    return ResponseEntity.status(404).body(new ErrorResponse("not_found", "Resource not found"));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleArgNotValid(final MethodArgumentNotValidException e) {
    final String msg =
        e.getBindingResult().getFieldErrors().stream()
            .map(err -> err.getField() + ": " + err.getDefaultMessage())
            .collect(Collectors.joining(", "));
    return ResponseEntity.status(422).body(new ErrorResponse("validation_error", msg));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneric(final Exception e) {
    log.error("Unhandled exception", e);
    return ResponseEntity.status(500)
        .body(new ErrorResponse("internal_error", "An unexpected error occurred"));
  }
}
