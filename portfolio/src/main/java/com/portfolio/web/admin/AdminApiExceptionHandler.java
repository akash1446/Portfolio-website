package com.portfolio.web.admin;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.ErrorResponse;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
/** Turns errors of the admin API into the same JSON shape: {"error": "...", "fields": {"name": "message"}}. */
@RestControllerAdvice(basePackages = "com.portfolio.web.admin")
public class AdminApiExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(AdminApiExceptionHandler.class);
  /** While developing, the dialog shows the real cause. Set app.show-error-details=false before you deploy. */
  @Value("${app.show-error-details:true}") private boolean showDetails;
  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<Map<String, Object>> status(ResponseStatusException e) {
    String msg = e.getReason() == null ? HttpStatus.valueOf(e.getStatusCode().value()).getReasonPhrase() : e.getReason();
    return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", msg));
  }
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<Map<String, Object>> invalid(MethodArgumentNotValidException e) {
    Map<String, String> fields = new LinkedHashMap<>();
    e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
    String first = fields.isEmpty() ? "Invalid request." : fields.entrySet().iterator().next().getKey() + " " + fields.values().iterator().next();
    return ResponseEntity.badRequest().body(Map.of("error", first, "fields", fields));
  }
  @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
  ResponseEntity<Map<String, Object>> unreadable(Exception e) { return ResponseEntity.badRequest().body(Map.of("error", "The request could not be read. Check the values you entered.")); }
  @ExceptionHandler(MaxUploadSizeExceededException.class)
  ResponseEntity<Map<String, Object>> tooBig(MaxUploadSizeExceededException e) { return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of("error", "The file is too large. The limit is 5 MB.")); }
  @ExceptionHandler(java.io.IOException.class)
  ResponseEntity<Map<String, Object>> io(java.io.IOException e) { return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "The file could not be read. Please try again.")); }
  /** Anything not handled above: Spring's own web errors keep their status, everything else is a logged 500. */
  @ExceptionHandler(Exception.class)
  ResponseEntity<Map<String, Object>> other(Exception e) {
    if (e instanceof ErrorResponse er) return ResponseEntity.status(er.getStatusCode()).body(Map.of("error", "The request could not be processed (" + er.getStatusCode().value() + ")."));
    log.error("Admin API request failed", e);
    Throwable root = e; while (root.getCause() != null && root.getCause() != root) root = root.getCause();
    String msg = showDetails ? "Server error: " + root.getClass().getSimpleName() + ": " + root.getMessage() : "Something went wrong on the server. Please try again.";
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", msg));
  }
}
