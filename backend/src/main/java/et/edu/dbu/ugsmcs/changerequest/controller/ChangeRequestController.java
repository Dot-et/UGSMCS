package et.edu.dbu.ugsmcs.changerequest.controller;

import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestInput;
import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestResponse;
import et.edu.dbu.ugsmcs.changerequest.service.ChangeRequestService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-3.12.8-3.12.11: Change Request REST endpoints.
 *
 * Security:
 *   /api/change-requests/**       ? any authenticated user (Officer needs to submit)
 *   /api/admin/change-requests/** ? Administrator only (URL rule in SecurityConfig)
 */
@RestController
public class ChangeRequestController {

    private final ChangeRequestService service;

    public ChangeRequestController(ChangeRequestService service) {
        this.service = service;
    }

    @PostMapping("/api/change-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public ChangeRequestResponse submit(@Valid @RequestBody ChangeRequestInput input,
                                        Authentication auth) {
        return service.submit(input, auth.getName());
    }

    @GetMapping("/api/change-requests/mine")
    public List<ChangeRequestResponse> listMine(Authentication auth) {
        return service.listMine(auth.getName());
    }

    @GetMapping("/api/admin/change-requests")
    public List<ChangeRequestResponse> listPending() {
        return service.listPending();
    }

    @PostMapping("/api/admin/change-requests/{id}/approve")
    public ChangeRequestResponse approve(@PathVariable Long id,
                                         @RequestBody(required = false) String note,
                                         Authentication auth) {
        return service.approve(id, auth.getName(), note);
    }

    @PostMapping("/api/admin/change-requests/{id}/reject")
    public ChangeRequestResponse reject(@PathVariable Long id,
                                        @RequestBody(required = false) String note,
                                        Authentication auth) {
        return service.reject(id, auth.getName(), note);
    }
}
