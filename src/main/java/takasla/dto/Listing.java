package takasla.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record Listing(
  @NotBlank @Size(max = 150) String title,
  @NotBlank @Size(max = 5000) String description,
  @NotBlank @Size(max = 80) String category,
  @NotBlank @Size(max = 30) String condition,
  @NotNull @Size(max = 5) List<@NotBlank @Size(max = 2048) String> images,
  String version
) {}
