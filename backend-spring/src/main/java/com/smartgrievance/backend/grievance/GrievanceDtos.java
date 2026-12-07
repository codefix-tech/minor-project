package com.smartgrievance.backend.grievance;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class GrievanceDtos {

    private GrievanceDtos() {}

    public record SubmitGrievanceRequest(
            String categoryId,
            String category,
            @NotBlank(message = "Title is required") String title,
            @NotBlank(message = "Description is required") String description,
            @NotNull(message = "Latitude is required") Double latitude,
            @NotNull(message = "Longitude is required") Double longitude,
            @NotBlank(message = "Location address is required") String locationAddress,
            List<String> attachments,
            String priority
    ) {}

    public record FeedbackRequest(
            @NotNull(message = "Rating between 1 and 5 is required")
            @Min(value = 1, message = "Rating between 1 and 5 is required")
            @Max(value = 5, message = "Rating between 1 and 5 is required")
            Integer rating,
            String comments
    ) {}

    public record ReopenRequest(
            @NotBlank(message = "Reopening reason is required") String reason,
            List<String> attachments
    ) {}
}
