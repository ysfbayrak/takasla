package takasla.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Report(Long listing, Long deal, @NotBlank @Size(max = 2000) String reason) {}
