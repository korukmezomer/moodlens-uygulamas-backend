package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.AdminDashboardStatsResponse;
import com.example.mobilbackend.entity.*;
import com.example.mobilbackend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminStatsService {

    private final UserRepository userRepository;
    private final PlaceRepository placeRepository;
    private final EmotionLogRepository emotionLogRepository;
    private final RecommendationRepository recommendationRepository;
    private final FavoriteRepository favoriteRepository;
    private final PlaceVisitRepository placeVisitRepository;
    private final StoryRepository storyRepository;

    @Transactional(readOnly = true)
    public AdminDashboardStatsResponse getDashboardStats() {
        long totalUsers = userRepository.count();
        long totalPlaces = placeRepository.count();
        long totalEmotionLogs = emotionLogRepository.count();
        long totalRecommendations = recommendationRepository.count();
        long totalEditorChoicePlaces = placeRepository.findByIsEditorChoiceTrue().size();
        long totalFavorites = favoriteRepository.count();
        long totalVisits = placeVisitRepository.count();
        long totalStories = storyRepository.count();

        List<AdminDashboardStatsResponse.RecentActivity> activities = getRecentActivities();

        return AdminDashboardStatsResponse.builder()
                .totalUsers(totalUsers)
                .totalPlaces(totalPlaces)
                .totalEmotionLogs(totalEmotionLogs)
                .totalRecommendations(totalRecommendations)
                .totalEditorChoicePlaces(totalEditorChoicePlaces)
                .totalFavorites(totalFavorites)
                .totalVisits(totalVisits)
                .totalStories(totalStories)
                .recentActivities(activities)
                .build();
    }

    @Transactional(readOnly = true)
    private List<AdminDashboardStatsResponse.RecentActivity> getRecentActivities() {
        List<AdminDashboardStatsResponse.RecentActivity> activities = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

        // Son 10 kullanıcı kaydı
        List<User> recentUsers = userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getCreatedAt).reversed())
                .limit(5)
                .collect(Collectors.toList());

        for (User user : recentUsers) {
            activities.add(AdminDashboardStatsResponse.RecentActivity.builder()
                    .type("USER_REGISTERED")
                    .title("Yeni kullanıcı kaydı: " + user.getUsername())
                    .subtitle(user.getEmail())
                    .timestamp(user.getCreatedAt().format(formatter))
                    .build());
        }

        // Son 5 emotion log
        List<EmotionLog> recentEmotionLogs = emotionLogRepository.findAllWithEmotionAndUser().stream()
                .sorted(Comparator.comparing(EmotionLog::getCreatedAt).reversed())
                .limit(3)
                .collect(Collectors.toList());

        for (EmotionLog log : recentEmotionLogs) {
            activities.add(AdminDashboardStatsResponse.RecentActivity.builder()
                    .type("EMOTION_LOGGED")
                    .title("Yeni duygu analizi: " + log.getDetectedEmotion().getDisplayName())
                    .subtitle("Kullanıcı: " + log.getUser().getUsername())
                    .timestamp(log.getCreatedAt().format(formatter))
                    .build());
        }

        // Son 5 editör seçimi mekan
        List<Place> recentEditorChoice = placeRepository.findByIsEditorChoiceTrue().stream()
                .sorted((p1, p2) -> {
                    LocalDateTime date1 = p1.getUpdatedAt() != null ? p1.getUpdatedAt() : p1.getCreatedAt();
                    LocalDateTime date2 = p2.getUpdatedAt() != null ? p2.getUpdatedAt() : p2.getCreatedAt();
                    return date2.compareTo(date1);
                })
                .limit(2)
                .collect(Collectors.toList());

        for (Place place : recentEditorChoice) {
            LocalDateTime timestamp = place.getUpdatedAt() != null ? place.getUpdatedAt() : place.getCreatedAt();
            activities.add(AdminDashboardStatsResponse.RecentActivity.builder()
                    .type("PLACE_ADDED")
                    .title("Editör seçimi: " + place.getName())
                    .subtitle(place.getAddress() != null ? place.getAddress() : "")
                    .timestamp(timestamp.format(formatter))
                    .build());
        }

        // Tarihe göre sırala ve en son 10'unu al
        return activities.stream()
                .sorted(Comparator.comparing(AdminDashboardStatsResponse.RecentActivity::getTimestamp).reversed())
                .limit(10)
                .collect(Collectors.toList());
    }
}

