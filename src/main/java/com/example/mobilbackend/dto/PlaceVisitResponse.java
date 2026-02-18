package com.example.mobilbackend.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PlaceVisitResponse {
    private Long id;
    private String placeExternalId;
    private String placeName;
    private String placeCategory;
    private Double latitude;
    private Double longitude;
    private LocalDateTime visitedAt;
    private Integer rating;
    private String review;
    private Integer visitCount; // Kaç kere ziyaret edildi
}

