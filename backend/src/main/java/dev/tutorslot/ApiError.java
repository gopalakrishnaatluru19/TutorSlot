package dev.tutorslot;

import org.springframework.http.HttpStatus;

class ApiError extends RuntimeException {
  final HttpStatus status;
  final String code;

  ApiError(HttpStatus status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  static ApiError denied() {
    return new ApiError(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this action");
  }

  static ApiError missing() {
    return new ApiError(HttpStatus.NOT_FOUND, "NOT_FOUND", "Record not found");
  }

  static ApiError bad(String message) {
    return new ApiError(HttpStatus.BAD_REQUEST, "INVALID_INPUT", message);
  }

  static ApiError login(String message) {
    return new ApiError(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", message);
  }

  static ApiError conflict(String code, String message) {
    return new ApiError(HttpStatus.CONFLICT, code, message);
  }
}
