export const strings = {
  gate: {
    identityVerified: "I checked the ID card / identity document",
    identifierConfirmed: "Physical serial / asset tag matches the record",
    authorizationVerified: "I inspected the paper authorization",
  },
  blockReason: {
    RECORD_NOT_FOUND: "The material record was not found.",
    RECORD_INACTIVE: "The material record is deactivated.",
    NOT_APPROVED: "The material record is not approved yet.",
    LIFECYCLE_RESTRICTED: "The material's lifecycle status blocks movement.",
    IDENTIFIER_MISMATCH: "The physical identifier does not match the material record.",
    OWNER_MISMATCH: "The presenter is not the recorded owner.",
    ALREADY_INSIDE: "This material is already INSIDE the university.",
    ALREADY_OUTSIDE: "This material is already OUTSIDE the university.",
  },
} as const;
