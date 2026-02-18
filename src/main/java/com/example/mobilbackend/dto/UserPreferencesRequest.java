package com.example.mobilbackend.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserPreferencesRequest {
    private Boolean preferQuiet;
    private Integer maxDistanceMeters;
    private List<String> preferredTags;
}

