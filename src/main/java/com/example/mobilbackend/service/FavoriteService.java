package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.FavoriteRequest;
import com.example.mobilbackend.dto.FavoriteResponse;
import com.example.mobilbackend.entity.Favorite;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.FavoriteRepository;
import com.example.mobilbackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;

    /**
     * Kullanıcının favorilerine mekan ekler
     */
    @Transactional
    public FavoriteResponse addFavorite(Long userId, FavoriteRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Zaten favorilerde var mı kontrol et
        Optional<Favorite> existing = favoriteRepository.findByUserIdAndPlaceExternalId(
                userId, request.getPlaceExternalId());
        
        if (existing.isPresent()) {
            log.info("Place {} already in favorites for user {}", request.getPlaceName(), userId);
            return mapToResponse(existing.get());
        }

        Favorite favorite = Favorite.builder()
                .user(user)
                .placeExternalId(request.getPlaceExternalId())
                .placeName(request.getPlaceName())
                .placeCategory(request.getPlaceCategory())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .address(request.getAddress())
                .rating(request.getRating())
                .imageUrl(request.getImageUrl())
                .build();

        favoriteRepository.save(favorite);
        
        log.info("User {} added place {} to favorites", userId, request.getPlaceName());

        return mapToResponse(favorite);
    }

    /**
     * Kullanıcının favorilerinden mekanı çıkarır
     */
    @Transactional
    public void removeFavorite(Long userId, String placeExternalId) {
        favoriteRepository.deleteByUserIdAndPlaceExternalId(userId, placeExternalId);
        log.info("User {} removed place {} from favorites", userId, placeExternalId);
    }

    /**
     * Kullanıcının favorilerini getirir
     */
    public List<FavoriteResponse> getUserFavorites(Long userId) {
        List<Favorite> favorites = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return favorites.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Kullanıcının bir mekanı favorilerinde olup olmadığını kontrol eder
     */
    public boolean isFavorite(Long userId, String placeExternalId) {
        return favoriteRepository.findByUserIdAndPlaceExternalId(userId, placeExternalId)
                .isPresent();
    }

    /**
     * Kullanıcının favori sayısını getirir
     */
    public Long getFavoriteCount(Long userId) {
        return favoriteRepository.countByUserId(userId);
    }

    private FavoriteResponse mapToResponse(Favorite favorite) {
        return FavoriteResponse.builder()
                .id(favorite.getId())
                .placeExternalId(favorite.getPlaceExternalId())
                .placeName(favorite.getPlaceName())
                .placeCategory(favorite.getPlaceCategory())
                .latitude(favorite.getLatitude())
                .longitude(favorite.getLongitude())
                .address(favorite.getAddress())
                .rating(favorite.getRating())
                .imageUrl(favorite.getImageUrl())
                .createdAt(favorite.getCreatedAt())
                .build();
    }
}

