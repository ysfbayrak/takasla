package takasla.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public record Proposal(
  long receiver,
  @NotEmpty List<@NotNull @Positive Long> offered,
  @NotEmpty List<@NotNull @Positive Long> requested,
  @NotNull @Digits(integer = 10, fraction = 2) BigDecimal cash,
  String version
) {}
