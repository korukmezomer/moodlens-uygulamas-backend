package com.example.mobilbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FavoriteRequest {
    @NotBlank(message = "Place external ID is required")
    private String placeExternalId;
    
    @NotBlank(message = "Place name is required")
    private String placeName;
    
    private String placeCategory;
    
    @NotNull(message = "Latitude is required")
    private Double latitude;
    
    @NotNull(message = "Longitude is required")
    private Double longitude;
    
    private String address;
    
    private Double rating;
    
    private String imageUrl;
}

