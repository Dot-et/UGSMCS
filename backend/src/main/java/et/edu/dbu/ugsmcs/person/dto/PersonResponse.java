package et.edu.dbu.ugsmcs.person.dto;

import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;

public record PersonResponse(Long id, PersonType personType, String fullName,
                             String identificationNumber, String guestId,
                             String identityDocumentType, String identityDocumentNumber,
                             String phone, boolean active, boolean hasPhoto) {

    public static PersonResponse from(Person p) {
        return new PersonResponse(p.getId(), p.getPersonType(), p.getFullName(),
                p.getIdentificationNumber(), p.getGuestId(),
                p.getIdentityDocumentType(), p.getIdentityDocumentNumber(),
                p.getPhone(), p.isActive(),
                p.getPhotographReference() != null && !p.getPhotographReference().isBlank());
    }
}
