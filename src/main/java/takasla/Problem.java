package takasla;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class Problem extends RuntimeException {

  final int code;

  Problem(int code, String message) {
    super(message);
    this.code = code;
  }

  static Problem missing() {
    return new Problem(404, "Kayıt bulunamadı.");
  }

  static void allow(boolean ok) {
    if (!ok) throw new Problem(403, "Bu işlem için yetkiniz yok.");
  }

  static void check(boolean ok, String message) {
    if (!ok) throw new Problem(409, message);
  }

  static void valid(boolean ok) {
    if (!ok) throw new Problem(400, "Alanları kontrol edin.");
  }
}

@RestControllerAdvice
class GlobalExceptionHandler {

  @ExceptionHandler(Problem.class)
  ResponseEntity<?> error(Problem e) {
    return ResponseEntity.status(e.code).body(Map.of("message", e.getMessage()));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<?> duplicate() {
    return error(new Problem(409, "Kayıt zaten var veya veriler uyumsuz."));
  }

  @ExceptionHandler(org.springframework.dao.DataAccessException.class)
  ResponseEntity<?> database(org.springframework.dao.DataAccessException exception) {
    // Do not expose PostgreSQL error details or bound values in application logs.
    org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class).error(
      "Database operation failed: {}",
      exception.getClass().getSimpleName()
    );
    return error(new Problem(500, "Veritabanı işlemi tamamlanamadı."));
  }

  @ExceptionHandler({
    MethodArgumentNotValidException.class,
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class,
  })
  ResponseEntity<?> invalid() {
    return error(new Problem(400, "Alanları ve uzunluklarını kontrol edin."));
  }
}
