package et.edu.dbu.ugsmcs.changerequest.dto;

import et.edu.dbu.ugsmcs.changerequest.entity.ChangeRequest;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestStatus;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestType;
import java.time.Instant;

public record ChangeRequestResponse(Long id, RequestType requestType, String recordType,
                                    Long recordId, String fieldName, String proposedValue,
                                    String reason, String requestedBy, Instant requestedAt,
                                    RequestStatus status, String decidedBy, Instant decidedAt,
                                    String decisionNote) {

    public static ChangeRequestResponse from(ChangeRequest c) {
        return new ChangeRequestResponse(c.getId(), c.getRequestType(), c.getRecordType(),
                c.getRecordId(), c.getFieldName(), c.getProposedValue(), c.getReason(),
                c.getRequestedBy(), c.getRequestedAt(), c.getStatus(),
                c.getDecidedBy(), c.getDecidedAt(), c.getDecisionNote());
    }
}
