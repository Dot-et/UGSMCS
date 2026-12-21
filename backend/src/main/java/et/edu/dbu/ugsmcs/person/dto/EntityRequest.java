package et.edu.dbu.ugsmcs.person.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EntityRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description) {
}