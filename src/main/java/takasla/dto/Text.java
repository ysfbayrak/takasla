package takasla.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Text(@NotBlank @Size(max = 2000) String content) {}
