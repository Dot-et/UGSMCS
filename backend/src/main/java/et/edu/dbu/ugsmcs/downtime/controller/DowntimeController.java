package et.edu.dbu.ugsmcs.downtime.controller;

import et.edu.dbu.ugsmcs.downtime.dto.DowntimeRecordInput;
import et.edu.dbu.ugsmcs.downtime.dto.DowntimeRecordResponse;
import et.edu.dbu.ugsmcs.downtime.service.DowntimeReconciliationService;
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
 * FR-3.15.1-3.15.10: Downtime Reconciliation REST endpoints.
 *
 * Security:
 *   /api/downtime-records/**       ? any authenticated user
 *   /api/admin/downtime-records/** ? Administrator only (URL rule in SecurityConfig)
 */
@RestController
public class DowntimeController {

    private final DowntimeReconciliationService service;

    public DowntimeController(DowntimeReconciliationService service) {
        this.service = service;
    }

    @PostMapping("/api/downtime-records")
    @ResponseStatus(HttpStatus.CREATED)
    public DowntimeRecordResponse submit(@Valid @RequestBody DowntimeRecordInput input,
                                         Authentication auth) {
        return service.submit(input, auth.getName());
    }

    @GetMapping("/api/downtime-records/mine")
    public List<DowntimeRecordResponse> listMine(Authentication auth) {
        return service.listByOfficer(auth.getName());
    }

    @GetMapping("/api/admin/downtime-records/pending-approval")
    public List<DowntimeRecordResponse> listPendingApproval() {
        return service.listPendingApproval();
    }

    @GetMapping("/api/admin/downtime-records/pending-reconciliation")
    public List<DowntimeRecordResponse> listPendingReconciliation() {
        return service.listPendingReconciliation();
    }

    @PostMapping("/api/admin/downtime-records/{id}/approve")
    public DowntimeRecordResponse approve(@PathVariable Long id,
                                          @RequestBody(required = false) String note,
                                          Authentication auth) {
        return service.approve(id, auth.getName(), note);
    }

    @PostMapping("/api/admin/downtime-records/{id}/reject")
    public DowntimeRecordResponse reject(@PathVariable Long id,
                                         @RequestBody(required = false) String note,
                                         Authentication auth) {
        return service.rejectApproval(id, auth.getName(), note);
    }

    @PostMapping("/api/downtime-records/{id}/reconcile")
    public DowntimeRecordResponse reconcile(@PathVariable Long id,
                                            @RequestBody(required = false) String note,
                                            Authentication auth) {
        return service.reconcile(id, auth.getName(), note);
    }

    @PostMapping("/api/admin/downtime-records/{id}/reject-reconciliation")
    public DowntimeRecordResponse rejectReconciliation(@PathVariable Long id,
                                                       @RequestBody(required = false) String note,
                                                       Authentication auth) {
        return service.rejectReconciliation(id, auth.getName(), note);
    }
}
