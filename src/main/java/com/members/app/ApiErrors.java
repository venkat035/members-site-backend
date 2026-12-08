package com.members.app;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiErrors {          
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException e) {
    String msg = e.getBindingResult().getFieldErrors().stream().findFirst()
        .map(f -> f.getField() + ": " + f.getDefaultMessage()).orElse("Invalid input");
    return ResponseEntity.badRequest().body(Map.of("error", msg));
  }

  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
    String msg = e.getReason() != null ? e.getReason() : "Request failed";
    return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", msg));
  }
}
