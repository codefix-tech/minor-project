package com.smartgrievance.backend.officer;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class OfficerDtos {

    private OfficerDtos() {}

    public record UpdateStatusRequest(
            @NotBlank(message = "Target status is required") String status,
            String remarks,
            List<String> resolutionProof
    ) {}

    public record AddRemarkRequest(
            @NotBlank(message = "Remark text is required") String remark,
            Boolean isInternal
    ) {}
}
