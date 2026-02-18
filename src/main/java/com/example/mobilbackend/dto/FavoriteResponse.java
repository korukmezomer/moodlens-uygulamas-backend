package com.example.mobilbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FavoriteResponse {
    private Long id;
    private String placeExternalId;
    private String placeName;
    private String placeCategory;
    private Double latitude;
    private Double longitude;
    private String address;
    private Double rating;
    private String imageUrl;
    private LocalDateTime createdAt;
}

