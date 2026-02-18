package com.example.mobilbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlaceRecommendationResponse {
    private Long id;
    private String name;
    private String description;
    private String address;
    private Double latitude;
    private Double longitude;
    private List<String> tags;
    private Float rating;
    private Float score;
    private Double distanceMeters; // Metre cinsinden
    private Double distance; // KM cinsinden (Flutter için)
    private String category; // Kategori (event, cafe, park, vb.)
    private String openHours;
    private String imageUrl;
    private String website;
    private String phone;
    private String externalId; // Google Places ID
}

