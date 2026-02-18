package com.example.mobilbackend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RecommendationFeedbackRequest {
    @NotNull(message = "Recommendation ID is required")
    private Long recommendationId;

    @NotNull(message = "Action is required")
    private String action; // "clicked" or "dismissed"
}

