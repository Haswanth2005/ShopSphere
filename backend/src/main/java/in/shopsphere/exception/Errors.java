package in.shopsphere.exception;

import java.util.Map;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
@lombok.extern.slf4j.Slf4j
public class Errors {
  @ExceptionHandler(Exception.class)
  ResponseEntity<?> error(Exception e) {
    int status = 400;
    String msg = "Check the fields and try again.";
    if (e instanceof ResponseStatusException x) {
      status = x.getStatusCode().value();
      msg = x.getReason();
    } else if (e instanceof MethodArgumentNotValidException x && x.getFieldError() != null)
      msg = x.getFieldError().getField() + " " + x.getFieldError().getDefaultMessage();
    else if (e instanceof DataIntegrityViolationException) {
      status = 409;
      msg = "Duplicate value or record still in use.";
    } else if (e instanceof MaxUploadSizeExceededException) {
      status = 413;
      msg = "Maximum upload size is 4 MB.";
    } else if (e instanceof org.springframework.web.servlet.resource.NoResourceFoundException)
      status = 404;
    else if (!(e instanceof org.springframework.http.converter.HttpMessageNotReadableException
        || e instanceof IllegalArgumentException
        || e instanceof org.springframework.beans.TypeMismatchException
        || e instanceof jakarta.servlet.ServletException)) {
      status = 500;
      msg = "Unable to complete request.";
      log.error("Request failed: {}", e.getClass().getName());
    }
    return ResponseEntity.status(status)
        .body(Map.of("error", msg == null ? "Invalid request" : msg));
  }
}
