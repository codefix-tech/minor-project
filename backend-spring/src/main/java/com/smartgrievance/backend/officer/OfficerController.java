package com.smartgrievance.backend.officer;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/officer")
@PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'SENIOR_OFFICER', 'ADMINISTRATOR')")
public class OfficerController {

    private final OfficerService officerService;

    public OfficerController(OfficerService officerService) {
        this.officerService = officerService;
    }

    @GetMapping("/grievances")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getQueue(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest req
    ) {
        List<Map<String, Object>> queue = officerService.getOfficerQueue(principal);
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("totalQueue", queue.size());
        meta.put("departmentId", principal.departmentId());
        return ResponseEntity.ok(ApiResponse.success(
                queue, "Officer queue retrieved", req.getRequestURI(), meta
        ));
    }

    @PatchMapping("/grievances/{id}/status")
    public ResponseEntity<ApiResponse<GrievanceDocument>> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody OfficerDtos.UpdateStatusRequest request,
            HttpServletRequest req
    ) {
        GrievanceDocument updated = officerService.updateStatus(principal, id, request, req.getRemoteAddr());
        return ResponseEntity.ok(ApiResponse.success(
                updated, "Status updated to " + updated.getStatus(), req.getRequestURI()
        ));
    }

    @PostMapping("/grievances/{id}/remarks")
    public ResponseEntity<ApiResponse<GrievanceDocument.RemarkRecord>> addRemark(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody OfficerDtos.AddRemarkRequest request,
            HttpServletRequest req
    ) {
        GrievanceDocument.RemarkRecord record = officerService.addRemark(principal, id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                record, "Investigation remark added", req.getRequestURI()
        ));
    }
}
