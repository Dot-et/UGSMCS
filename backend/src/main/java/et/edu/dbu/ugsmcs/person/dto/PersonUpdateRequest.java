package et.edu.dbu.ugsmcs.person.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PersonUpdateRequest(
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 30) String phone) {
}