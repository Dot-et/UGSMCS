package et.edu.dbu.ugsmcs.person.dto;

import et.edu.dbu.ugsmcs.person.entity.PersonType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** identityVerified: the officer confirms they checked the ID card / identity document. */
public record PersonRequest(
        @NotNull PersonType personType,
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 50) String identificationNumber,
        @Size(max = 50) String identityDocumentType,
        @Size(max = 50) String identityDocumentNumber,
        @Size(max = 30) String phone,
        boolean identityVerified) {
}