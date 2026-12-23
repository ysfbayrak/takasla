package takasla.exception;

public class Problem extends RuntimeException {

  final int code;

  public Problem(int code, String message) {
    super(message);
    this.code = code;
  }

  public static Problem missing() {
    return new Problem(404, "Record not found.");
  }

  public static void allow(boolean ok) {
    if (!ok) throw new Problem(403, "You do not have permission to perform this action.");
  }

  public static void check(boolean ok, String message) {
    if (!ok) throw new Problem(409, message);
  }

  public static void valid(boolean ok) {
    if (!ok) throw new Problem(400, "Check the form fields.");
  }
}
