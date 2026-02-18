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
public class PlaceDetailsResponse {
    private Long id;
    private String name;
    private String description;
    private String address;
    private Double latitude;
    private Double longitude;
    private List<String> tags;
    private Float rating;
    private Integer userRatingsTotal;
    private String category;
    private String openHours;
    private String imageUrl;
    private String website;
    private String phone;
    private Boolean isOpen;
    private Integer priceLevel;
    private List<PlacePhoto> photos;
    private List<PlaceReview> reviews;
    private String externalId; // Google Places ID
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlacePhoto {
        private String photoReference;
        private String url;
        private Integer width;
        private Integer height;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlaceReview {
        private String authorName;
        private String authorUrl;
        private String profilePhotoUrl;
        private Integer rating;
        private String relativeTimeDescription;
        private String text;
        private Long time;
    }
}

