package com.example.mobilbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardStatsResponse {
    private Long totalUsers;
    private Long totalPlaces;
    private Long totalEmotionLogs;
    private Long totalRecommendations;
    private Long totalEditorChoicePlaces;
    private Long totalFavorites;
    private Long totalVisits;
    private Long totalStories;
    private List<RecentActivity> recentActivities;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecentActivity {
        private String type; // "USER_REGISTERED", "PLACE_ADDED", "EMOTION_LOGGED", "RECOMMENDATION_CREATED"
        private String title;
        private String subtitle;
        private String timestamp; // ISO format
    }
}

