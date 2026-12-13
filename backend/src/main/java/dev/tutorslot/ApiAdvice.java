package dev.tutorslot;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
class ApiAdvice {
  record Problem(String code, String message) {}

  @ExceptionHandler(ApiError.class)
  ResponseEntity<Problem> problem(ApiError e) {
    return ResponseEntity.status(e.status).body(new Problem(e.code, e.getMessage()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<Problem> invalid(MethodArgumentNotValidException e) {
    var field = e.getBindingResult().getFieldErrors().get(0);
    return ResponseEntity.badRequest()
        .body(new Problem("INVALID_INPUT", field.getField() + " " + field.getDefaultMessage()));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<Problem> badJson() {
    return ResponseEntity.badRequest()
        .body(new Problem("INVALID_INPUT", "Check the submitted values"));
  }
}
