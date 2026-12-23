package et.edu.dbu.ugsmcs.transaction.entity;

/** FR-3.8.16 block reasons, in the order in which they are checked. */
/** The 8 SRS-defined block reasons (FR-3.8.6/FR-3.8.8). */
public enum BlockReason {
    RECORD_NOT_FOUND("No material record was found"),
    RECORD_INACTIVE("The material record is inactive"),
    NOT_APPROVED("The material record is not approved"),
    LIFECYCLE_RESTRICTED("The material is lost, stolen or transferred"),
    IDENTIFIER_MISMATCH("The physical identifier does not match the record"),
    OWNER_MISMATCH("The person presenting the material is not the registered owner"),
    ALREADY_INSIDE("The material is already inside"),
    ALREADY_OUTSIDE("The material is already outside");

    private final String message;

    BlockReason(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
