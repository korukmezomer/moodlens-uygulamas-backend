package com.example.mobilbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmotionLogResponse {
    private Long id;
    private String emotionKey;
    private String emotionDisplayName;
    private Float confidence;
    private Double latitude;
    private Double longitude;
    private LocalDateTime createdAt;
    private List<PlaceRecommendationResponse> recommendations;
}

