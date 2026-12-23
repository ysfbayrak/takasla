package takasla.exception;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(Problem.class)
  ResponseEntity<?> error(Problem e) {
    return ResponseEntity.status(e.code).body(Map.of("message", e.getMessage()));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<?> duplicate() {
    return error(new Problem(409, "The record already exists or conflicts with other data."));
  }

  @ExceptionHandler(org.springframework.dao.DataAccessException.class)
  ResponseEntity<?> database(org.springframework.dao.DataAccessException exception) {
    // Do not expose PostgreSQL error details or bound values in application logs.
    org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class).error(
      "Database operation failed: {}",
      exception.getClass().getSimpleName()
    );
    return error(new Problem(500, "The database operation failed."));
  }

  @ExceptionHandler({
    MethodArgumentNotValidException.class,
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
  })
  ResponseEntity<?> invalid() {
    return error(new Problem(400, "Check the input values and their lengths."));
  }
}
