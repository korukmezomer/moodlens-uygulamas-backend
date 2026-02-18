package com.example.mobilbackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PlaceVisitRequest {
    
    @NotBlank(message = "Place external ID is required")
    private String placeExternalId;
    
    @NotBlank(message = "Place name is required")
    private String placeName;
    
    private String placeCategory;
    
    @NotNull(message = "Latitude is required")
    private Double latitude;
    
    @NotNull(message = "Longitude is required")
    private Double longitude;
    
    @Min(1)
    @Max(5)
    private Integer rating; // 1-5 arası (opsiyonel)
    
    private String review; // Opsiyonel
}

