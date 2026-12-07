package com.smartgrievance.backend.grievance;

import com.smartgrievance.backend.common.dto.ApiResponse;
import com.smartgrievance.backend.model.GrievanceDocument;
import com.smartgrievance.backend.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/grievances", "/api/grievances"})
public class GrievanceController {

    private final GrievanceService grievanceService;

    public GrievanceController(GrievanceService grievanceService) {
        this.grievanceService = grievanceService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<GrievanceDocument>>> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String priority,
            HttpServletRequest req
    ) {
        List<GrievanceDocument> list = grievanceService.listGrievances(principal, status, category, priority);
        return ResponseEntity.ok(ApiResponse.success(
                list,
                "Grievances retrieved",
                req.getRequestURI(),
                Map.of("totalCount", list.size())
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GrievanceDocument>> getById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            HttpServletRequest req
    ) {
        GrievanceDocument grievance = grievanceService.getGrievanceById(principal, id);
        return ResponseEntity.ok(ApiResponse.success(
                grievance, "Grievance details retrieved", req.getRequestURI()
        ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GrievanceDocument>> submit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody GrievanceDtos.SubmitGrievanceRequest request,
            HttpServletRequest req
    ) {
        GrievanceDocument created = grievanceService.submitGrievance(principal, request, req.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                created, "Grievance submitted successfully", req.getRequestURI()
        ));
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<ApiResponse<GrievanceDocument.FeedbackRecord>> submitFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody GrievanceDtos.FeedbackRequest request,
            HttpServletRequest req
    ) {
        GrievanceDocument.FeedbackRecord feedback = grievanceService.submitFeedback(principal, id, request);
        return ResponseEntity.ok(ApiResponse.success(
                feedback, "Thank you for your feedback! Grievance closed.", req.getRequestURI()
        ));
    }

    @PostMapping("/{id}/reopen")
    public ResponseEntity<ApiResponse<GrievanceDocument>> requestReopen(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @Valid @RequestBody GrievanceDtos.ReopenRequest request,
            HttpServletRequest req
    ) {
        GrievanceDocument reopened = grievanceService.requestReopen(principal, id, request);
        return ResponseEntity.ok(ApiResponse.success(
                reopened, "Grievance reopened successfully", req.getRequestURI()
        ));
    }
}
