package com.example.mobilbackend.controller;

import com.example.mobilbackend.dto.AdminDashboardStatsResponse;
import com.example.mobilbackend.dto.UserListResponse;
import com.example.mobilbackend.entity.Place;
import com.example.mobilbackend.entity.Story;
import com.example.mobilbackend.entity.EmotionLog;
import com.example.mobilbackend.entity.Recommendation;
import com.example.mobilbackend.entity.Favorite;
import com.example.mobilbackend.repository.EmotionLogRepository;
import com.example.mobilbackend.repository.RecommendationRepository;
import com.example.mobilbackend.repository.FavoriteRepository;
import com.example.mobilbackend.service.AdminPlaceService;
import com.example.mobilbackend.service.AdminStatsService;
import com.example.mobilbackend.service.AdminUserService;
import com.example.mobilbackend.service.StoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class AdminController {

    private final AdminPlaceService adminPlaceService;
    private final AdminStatsService adminStatsService;
    private final AdminUserService adminUserService;
    private final StoryService storyService;
    private final EmotionLogRepository emotionLogRepository;
    private final RecommendationRepository recommendationRepository;
    private final FavoriteRepository favoriteRepository;

    /**
     * Google Places API'den mekan arama (Admin only)
     */
    @GetMapping("/places/search")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> searchPlaces(
            @RequestParam String query,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false, defaultValue = "5000") Integer radius) {
        
        // Default location (Malatya) if not provided
        if (latitude == null || longitude == null) {
            latitude = 38.3554;
            longitude = 38.3095;
        }
        
        List<Map<String, Object>> places = adminPlaceService.searchPlaces(query, latitude, longitude, radius);
        return ResponseEntity.ok(places);
    }

    /**
     * Mekanı editör seçimi olarak işaretle/kaldır (Admin only)
     */
    @PostMapping("/places/{placeId}/toggle-editor-choice")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> toggleEditorChoice(@PathVariable String placeId) {
        boolean success = adminPlaceService.toggleEditorChoice(placeId);
        if (success) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Editör seçimi güncellendi"));
        } else {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "İşlem başarısız"));
        }
    }

    /**
     * Tüm editör seçimi mekanları getir (Admin only)
     */
    @GetMapping("/places/editor-choice")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Place>> getEditorChoicePlaces() {
        List<Place> places = adminPlaceService.getEditorChoicePlaces();
        return ResponseEntity.ok(places);
    }

    /**
     * Dashboard istatistiklerini getir (Admin only)
     */
    @GetMapping("/dashboard/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminDashboardStatsResponse> getDashboardStats() {
        AdminDashboardStatsResponse stats = adminStatsService.getDashboardStats();
        return ResponseEntity.ok(stats);
    }

    /**
     * Tüm kullanıcıları listele (Admin only)
     */
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserListResponse>> getAllUsers() {
        List<UserListResponse> users = adminUserService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    /**
     * Kullanıcı detaylarını getir (Admin only)
     */
    @GetMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserListResponse> getUserById(@PathVariable Long userId) {
        UserListResponse user = adminUserService.getUserById(userId);
        return ResponseEntity.ok(user);
    }

    /**
     * Yeni kullanıcı oluştur (Admin only)
     */
    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createUser(@RequestBody Map<String, String> request) {
        try {
            String username = request.get("username");
            String email = request.get("email");
            String password = request.get("password");
            String role = request.getOrDefault("role", "USER");

            if (username == null || email == null || password == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Username, email and password are required"
                ));
            }

            adminUserService.createUser(username, email, password, role);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "User created successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Kullanıcı güncelle (Admin only)
     */
    @PutMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> updateUser(
            @PathVariable Long userId,
            @RequestBody Map<String, Object> updates) {
        try {
            adminUserService.updateUser(userId, updates);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "User updated successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Kullanıcı sil (Admin only)
     */
    @DeleteMapping("/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteUser(@PathVariable Long userId) {
        try {
            adminUserService.deleteUser(userId);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "User deleted successfully"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Tüm storyleri listele (Admin only)
     */
    @GetMapping("/stories")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllStories() {
        try {
            List<Story> stories = storyService.getAllStories();
            List<Map<String, Object>> response = stories.stream()
                .map(story -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", story.getId());
                    if (story.getUser() != null) {
                        map.put("userId", story.getUser().getId());
                        map.put("username", story.getUser().getUsername() != null ? story.getUser().getUsername() : "");
                    } else {
                        map.put("userId", 0);
                        map.put("username", "");
                    }
                    map.put("imageUrl", story.getImageUrl() != null ? story.getImageUrl() : "");
                    map.put("caption", story.getCaption() != null ? story.getCaption() : "");
                    map.put("createdAt", story.getCreatedAt() != null ? story.getCreatedAt().toString() : "");
                    map.put("expiresAt", story.getExpiresAt() != null ? story.getExpiresAt().toString() : "");
                    try {
                        map.put("likeCount", storyService.getStoryLikeCount(story.getId()));
                        map.put("commentCount", storyService.getStoryCommentCount(story.getId()));
                        map.put("viewCount", storyService.getStoryViewCount(story.getId()));
                    } catch (Exception e) {
                        map.put("likeCount", 0);
                        map.put("commentCount", 0);
                        map.put("viewCount", 0);
                    }
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting all stories: {}", e.getMessage(), e);
            return ResponseEntity.ok(new java.util.ArrayList<>());
        }
    }

    /**
     * Kullanıcının storylerini getir (Admin only)
     */
    @GetMapping("/stories/user/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getUserStories(@PathVariable Long userId) {
        try {
            List<Story> stories = storyService.getAllUserStories(userId);
            List<Map<String, Object>> response = stories.stream()
                .map(story -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", story.getId());
                    if (story.getUser() != null) {
                        map.put("userId", story.getUser().getId());
                        map.put("username", story.getUser().getUsername() != null ? story.getUser().getUsername() : "");
                    } else {
                        map.put("userId", userId);
                        map.put("username", "Bilinmeyen");
                    }
                    map.put("imageUrl", story.getImageUrl() != null ? story.getImageUrl() : "");
                    map.put("caption", story.getCaption() != null ? story.getCaption() : "");
                    map.put("createdAt", story.getCreatedAt() != null ? story.getCreatedAt().toString() : "");
                    map.put("expiresAt", story.getExpiresAt() != null ? story.getExpiresAt().toString() : "");
                    try {
                        map.put("likeCount", storyService.getStoryLikeCount(story.getId()));
                        map.put("commentCount", storyService.getStoryCommentCount(story.getId()));
                        map.put("viewCount", storyService.getStoryViewCount(story.getId()));
                    } catch (Exception e) {
                        map.put("likeCount", 0);
                        map.put("commentCount", 0);
                        map.put("viewCount", 0);
                    }
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting user stories for userId {}: {}", userId, e.getMessage(), e);
            return ResponseEntity.ok(new java.util.ArrayList<>());
        }
    }

    /**
     * Story sil (Admin only)
     */
    @DeleteMapping("/stories/{storyId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteStory(@PathVariable Long storyId) {
        try {
            storyService.deleteStory(storyId);
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("success", true);
            response.put("message", "Story başarıyla silindi");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error deleting story {}: {}", storyId, e.getMessage(), e);
            Map<String, Object> errorResponse = new java.util.HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage() != null ? e.getMessage() : "Story silinirken hata oluştu");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * Tüm emotion log'ları getir (Admin only)
     */
    @GetMapping("/emotion-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllEmotionLogs() {
        try {
            List<EmotionLog> logs = emotionLogRepository.findAllWithEmotionAndUser();
            List<Map<String, Object>> response = logs.stream()
                .map(log -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", log.getId());
                    if (log.getUser() != null) {
                        map.put("userId", log.getUser().getId());
                        map.put("username", log.getUser().getUsername() != null ? log.getUser().getUsername() : "");
                    } else {
                        map.put("userId", 0);
                        map.put("username", "");
                    }
                    if (log.getDetectedEmotion() != null) {
                        map.put("emotionKey", log.getDetectedEmotion().getKey());
                        map.put("emotionDisplayName", log.getDetectedEmotion().getDisplayName());
                    } else {
                        map.put("emotionKey", "");
                        map.put("emotionDisplayName", "");
                    }
                    map.put("confidence", log.getConfidence());
                    map.put("latitude", log.getLatitude());
                    map.put("longitude", log.getLongitude());
                    map.put("createdAt", log.getCreatedAt() != null ? log.getCreatedAt().toString() : "");
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting all emotion logs: {}", e.getMessage(), e);
            return ResponseEntity.ok(new java.util.ArrayList<>());
        }
    }

    /**
     * Tüm önerileri getir (Admin only)
     */
    @GetMapping("/recommendations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllRecommendations() {
        try {
            List<Recommendation> recommendations = recommendationRepository.findAllWithUserAndPlace();
            List<Map<String, Object>> response = recommendations.stream()
                .map(rec -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", rec.getId());
                    if (rec.getUser() != null) {
                        map.put("userId", rec.getUser().getId());
                        map.put("username", rec.getUser().getUsername() != null ? rec.getUser().getUsername() : "");
                    } else {
                        map.put("userId", 0);
                        map.put("username", "");
                    }
                    if (rec.getEmotionLog() != null) {
                        map.put("emotionLogId", rec.getEmotionLog().getId());
                    } else {
                        map.put("emotionLogId", 0);
                    }
                    if (rec.getPlace() != null) {
                        map.put("placeId", rec.getPlace().getId());
                        map.put("placeName", rec.getPlace().getName() != null ? rec.getPlace().getName() : "");
                        map.put("placeExternalId", rec.getPlace().getExternalId() != null ? rec.getPlace().getExternalId() : "");
                    } else {
                        map.put("placeId", 0);
                        map.put("placeName", "");
                        map.put("placeExternalId", "");
                    }
                    map.put("score", rec.getScore());
                    map.put("createdAt", rec.getCreatedAt() != null ? rec.getCreatedAt().toString() : "");
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting all recommendations: {}", e.getMessage(), e);
            return ResponseEntity.ok(new java.util.ArrayList<>());
        }
    }

    /**
     * Tüm favorileri getir (Admin only)
     */
    @GetMapping("/favorites")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllFavorites() {
        try {
            List<Favorite> favorites = favoriteRepository.findAllWithUser();
            List<Map<String, Object>> response = favorites.stream()
                .map(fav -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", fav.getId());
                    map.put("placeName", fav.getPlaceName() != null ? fav.getPlaceName() : "");
                    map.put("placeCategory", fav.getPlaceCategory() != null ? fav.getPlaceCategory() : "");
                    map.put("address", fav.getAddress() != null ? fav.getAddress() : "");
                    map.put("rating", fav.getRating() != null ? fav.getRating() : 0.0);
                    map.put("imageUrl", fav.getImageUrl() != null ? fav.getImageUrl() : "");
                    map.put("placeExternalId", fav.getPlaceExternalId() != null ? fav.getPlaceExternalId() : "");
                    map.put("latitude", fav.getLatitude());
                    map.put("longitude", fav.getLongitude());
                    map.put("createdAt", fav.getCreatedAt() != null ? fav.getCreatedAt().toString() : "");
                    if (fav.getUser() != null) {
                        map.put("userId", fav.getUser().getId());
                        map.put("username", fav.getUser().getUsername() != null ? fav.getUser().getUsername() : "");
                    } else {
                        map.put("userId", 0);
                        map.put("username", "");
                    }
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting all favorites: {}", e.getMessage(), e);
            return ResponseEntity.ok(new java.util.ArrayList<>());
        }
    }

    /**
     * Emotion Log sil (Admin only)
     */
    @DeleteMapping("/emotion-logs/{emotionLogId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteEmotionLog(@PathVariable Long emotionLogId) {
        try {
            if (!emotionLogRepository.existsById(emotionLogId)) {
                Map<String, Object> errorResponse = new java.util.HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Emotion log bulunamadı");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            emotionLogRepository.deleteById(emotionLogId);
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("success", true);
            response.put("message", "Emotion log başarıyla silindi");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error deleting emotion log {}: {}", emotionLogId, e.getMessage(), e);
            Map<String, Object> errorResponse = new java.util.HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage() != null ? e.getMessage() : "Emotion log silinirken hata oluştu");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * Öneri sil (Admin only)
     */
    @DeleteMapping("/recommendations/{recommendationId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteRecommendation(@PathVariable Long recommendationId) {
        try {
            if (!recommendationRepository.existsById(recommendationId)) {
                Map<String, Object> errorResponse = new java.util.HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Öneri bulunamadı");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            recommendationRepository.deleteById(recommendationId);
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("success", true);
            response.put("message", "Öneri başarıyla silindi");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error deleting recommendation {}: {}", recommendationId, e.getMessage(), e);
            Map<String, Object> errorResponse = new java.util.HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage() != null ? e.getMessage() : "Öneri silinirken hata oluştu");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    /**
     * Favori sil (Admin only)
     */
    @DeleteMapping("/favorites/{favoriteId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteFavorite(@PathVariable Long favoriteId) {
        try {
            if (!favoriteRepository.existsById(favoriteId)) {
                Map<String, Object> errorResponse = new java.util.HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "Favori bulunamadı");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            favoriteRepository.deleteById(favoriteId);
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("success", true);
            response.put("message", "Favori başarıyla silindi");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error deleting favorite {}: {}", favoriteId, e.getMessage(), e);
            Map<String, Object> errorResponse = new java.util.HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage() != null ? e.getMessage() : "Favori silinirken hata oluştu");
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }
}
