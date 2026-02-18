package com.example.mobilbackend.controller;

import com.example.mobilbackend.entity.BlockedUser;
import com.example.mobilbackend.entity.Favorite;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.BlockedUserRepository;
import com.example.mobilbackend.repository.FavoriteRepository;
import com.example.mobilbackend.repository.FriendRepository;
import com.example.mobilbackend.repository.PlaceVisitRepository;
import com.example.mobilbackend.repository.UserRepository;
import com.example.mobilbackend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class UserController {
    
    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;
    private final FriendRepository friendRepository;
    private final BlockedUserRepository blockedUserRepository;
    private final PlaceVisitRepository placeVisitRepository;
    private final JwtUtil jwtUtil;
    
    @GetMapping("/{userId}")
    public ResponseEntity<Map<String, Object>> getUserProfile(
            @PathVariable Long userId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        // Mevcut kullanıcı ID'sini al
        Long currentUserId = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                currentUserId = jwtUtil.extractUserId(token);
            } catch (Exception e) {
                // Token geçersiz
            }
        }
        
        // Engellenmiş mi kontrol et
        if (currentUserId != null) {
            if (blockedUserRepository.existsByBlockerIdAndBlockedId(currentUserId, userId)) {
                return ResponseEntity.status(403).body(Map.of("error", "Bu kullanıcıyı engellediniz"));
            }
            if (blockedUserRepository.existsByBlockerIdAndBlockedId(userId, currentUserId)) {
                return ResponseEntity.status(403).body(Map.of("error", "Bu kullanıcı sizi engellemiş"));
            }
        }
        
        // İstatistikleri hesapla
        Long friendsCount = friendRepository.countFriendsByUserId(userId);
        Long favoritesCount = favoriteRepository.countByUserId(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("username", user.getUsername());
        
        // Email'i sadece kendi profili ise göster
        if (currentUserId != null && currentUserId.equals(userId)) {
            response.put("email", user.getEmail());
        }
        
        response.put("profilePictureUrl", user.getProfilePictureUrl());
        response.put("createdAt", user.getCreatedAt());
        response.put("friendsCount", friendsCount);
        response.put("favoritesCount", favoritesCount);
        
        // Arkadaş mı kontrol et
        if (currentUserId != null && !currentUserId.equals(userId)) {
            boolean areFriends = friendRepository.areFriends(currentUserId, userId);
            response.put("isFriend", areFriends);
            response.put("isBlocked", blockedUserRepository.existsByBlockerIdAndBlockedId(currentUserId, userId));
        }
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{userId}/favorites")
    public ResponseEntity<List<Map<String, Object>>> getUserFavorites(
            @PathVariable Long userId) {
        List<Favorite> favorites = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
        
        List<Map<String, Object>> response = favorites.stream()
            .map(fav -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", fav.getId());
                map.put("placeName", fav.getPlaceName());
                map.put("placeCategory", fav.getPlaceCategory());
                map.put("address", fav.getAddress());
                map.put("rating", fav.getRating());
                map.put("imageUrl", fav.getImageUrl());
                map.put("placeExternalId", fav.getPlaceExternalId());
                map.put("latitude", fav.getLatitude());
                map.put("longitude", fav.getLongitude());
                return map;
            })
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{userId}/recent-visits")
    public ResponseEntity<List<Map<String, Object>>> getUserRecentVisits(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") Integer limit) {
        var visits = placeVisitRepository.findByUserIdOrderByVisitedAtDesc(userId)
            .stream()
            .limit(limit)
            .map(visit -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", visit.getId());
                map.put("placeExternalId", visit.getPlaceExternalId());
                map.put("placeName", visit.getPlaceName());
                map.put("placeCategory", visit.getPlaceCategory());
                map.put("latitude", visit.getLatitude());
                map.put("longitude", visit.getLongitude());
                map.put("rating", visit.getRating());
                map.put("review", visit.getReview());
                map.put("visitedAt", visit.getVisitedAt().toString());
                return map;
            })
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(visits);
    }
    
    @GetMapping("/search")
    public ResponseEntity<List<Map<String, Object>>> searchUsers(
            @RequestParam String query,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        // Güvenlik kontrolleri
        if (query == null || query.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        // Minimum query uzunluğu (en az 2 karakter)
        String trimmedQuery = query.trim();
        if (trimmedQuery.length() < 2) {
            return ResponseEntity.ok(List.of());
        }
        
        // Maksimum query uzunluğu (SQL injection koruması)
        if (trimmedQuery.length() > 50) {
            trimmedQuery = trimmedQuery.substring(0, 50);
        }
        
        // Mevcut kullanıcı ID'sini al (kendi kendini aramada göstermemek için)
        Long currentUserId = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                currentUserId = jwtUtil.extractUserId(token);
            } catch (Exception e) {
                // Token geçersiz, devam et
            }
        }
        
        final Long finalCurrentUserId = currentUserId;
        final String searchQuery = trimmedQuery.toLowerCase();
        
        // Kullanıcıları ara (sadece username'e göre, email gizli)
        List<User> users = userRepository.findAll().stream()
            .filter(user -> {
                // Admin kullanıcılarını gösterme
                if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                    return false;
                }
                // Kendi kendini gösterme
                if (finalCurrentUserId != null && user.getId().equals(finalCurrentUserId)) {
                    return false;
                }
                // Username'e göre ara (case-insensitive)
                return user.getUsername().toLowerCase().contains(searchQuery);
            })
            .limit(20) // Maksimum 20 sonuç
            .collect(Collectors.toList());
        
        // Güvenli response oluştur (email gizli)
        List<Map<String, Object>> response = users.stream()
            .map(user -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", user.getId());
                map.put("username", user.getUsername());
                // Email'i GİZLE - güvenlik için
                map.put("profilePictureUrl", user.getProfilePictureUrl() != null ? user.getProfilePictureUrl() : "");
                return map;
            })
            .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/{userId}/block")
    public ResponseEntity<Map<String, Object>> blockUser(
            @PathVariable Long userId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }
        
        try {
            String token = authHeader.substring(7);
            Long currentUserId = jwtUtil.extractUserId(token);
            
            if (currentUserId == null) {
                return ResponseEntity.status(401).build();
            }
            
            if (currentUserId.equals(userId)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Kendinizi engelleyemezsiniz"));
            }
            
            User blocker = userRepository.findById(currentUserId)
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
            User blocked = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Engellenecek kullanıcı bulunamadı"));
            
            if (blockedUserRepository.existsByBlockerIdAndBlockedId(currentUserId, userId)) {
                return ResponseEntity.ok(Map.of("message", "Kullanıcı zaten engellenmiş"));
            }
            
            BlockedUser blockedUser = BlockedUser.builder()
                .blocker(blocker)
                .blocked(blocked)
                .build();
            
            blockedUserRepository.save(blockedUser);
            
            return ResponseEntity.ok(Map.of("message", "Kullanıcı engellendi"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @DeleteMapping("/{userId}/block")
    public ResponseEntity<Map<String, Object>> unblockUser(
            @PathVariable Long userId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).build();
        }
        
        try {
            String token = authHeader.substring(7);
            Long currentUserId = jwtUtil.extractUserId(token);
            
            if (currentUserId == null) {
                return ResponseEntity.status(401).build();
            }
            
            blockedUserRepository.deleteByBlockerIdAndBlockedId(currentUserId, userId);
            
            return ResponseEntity.ok(Map.of("message", "Kullanıcının engeli kaldırıldı"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

