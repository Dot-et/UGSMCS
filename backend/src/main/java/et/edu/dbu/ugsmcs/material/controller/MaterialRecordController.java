package et.edu.dbu.ugsmcs.material.controller;

import et.edu.dbu.ugsmcs.material.dto.LifecycleRequest;
import et.edu.dbu.ugsmcs.material.dto.MaterialRequest;
import et.edu.dbu.ugsmcs.material.dto.MaterialResponse;
import et.edu.dbu.ugsmcs.material.dto.StatusCorrectionRequest;
import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.service.MaterialRecordService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
/** Material record REST endpoints. */
public class MaterialRecordController {

    private final MaterialRecordService service;

    public MaterialRecordController(MaterialRecordService service) {
        this.service = service;
    }

    @GetMapping("/api/materials/by-person/{personId}")
    public List<MaterialResponse> byPerson(@PathVariable Long personId) {
        return service.findByPerson(personId);
    }

    @PostMapping("/api/materials")
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse register(@Valid @RequestBody MaterialRequest request, Authentication authentication) {
        return service.register(request, authentication.getName());
    }

    @GetMapping("/api/materials")
    public List<MaterialResponse> search(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) ApprovalStatus approvalStatus) {
        return service.search(q, approvalStatus);
    }

    @GetMapping("/api/materials/{id}")
    public MaterialResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PostMapping("/api/admin/materials/{id}/approve")
    public MaterialResponse approve(@PathVariable Long id, Authentication authentication) {
        return service.approve(id, authentication.getName());
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PostMapping("/api/admin/materials/{id}/reject")
    public MaterialResponse reject(@PathVariable Long id, Authentication authentication) {
        return service.reject(id, authentication.getName());
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PostMapping("/api/admin/materials/{id}/deactivate")
    public MaterialResponse deactivate(@PathVariable Long id, Authentication authentication) {
        return service.deactivate(id, authentication.getName());
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PutMapping("/api/admin/materials/{id}/lifecycle")
    public MaterialResponse lifecycle(@PathVariable Long id, @Valid @RequestBody LifecycleRequest request,
                                      Authentication authentication) {
        return service.changeLifecycle(id, request.lifecycleStatus(), authentication.getName());
    }

    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @PutMapping("/api/admin/materials/{id}/status")
    public MaterialResponse correctStatus(@PathVariable Long id, @Valid @RequestBody StatusCorrectionRequest request,
                                          Authentication authentication) {
        return service.correctStatus(id, request.currentStatus(), request.reason(), authentication.getName());
    }
}


