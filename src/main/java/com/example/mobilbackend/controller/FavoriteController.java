package com.example.mobilbackend.controller;

import com.example.mobilbackend.dto.FavoriteRequest;
import com.example.mobilbackend.dto.FavoriteResponse;
import com.example.mobilbackend.service.FavoriteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/favorites")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FavoriteController {

    private final FavoriteService favoriteService;

    /**
     * Favorilere mekan ekle
     */
    @PostMapping
    public ResponseEntity<FavoriteResponse> addFavorite(
            @Valid @RequestBody FavoriteRequest request,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        FavoriteResponse response = favoriteService.addFavorite(userId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Favorilerden mekan çıkar
     */
    @DeleteMapping("/{placeExternalId}")
    public ResponseEntity<Void> removeFavorite(
            @PathVariable String placeExternalId,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        favoriteService.removeFavorite(userId, placeExternalId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Kullanıcının favorilerini getir
     */
    @GetMapping
    public ResponseEntity<List<FavoriteResponse>> getUserFavorites(Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        List<FavoriteResponse> favorites = favoriteService.getUserFavorites(userId);
        return ResponseEntity.ok(favorites);
    }

    /**
     * Mekanın favorilerde olup olmadığını kontrol et
     */
    @GetMapping("/check/{placeExternalId}")
    public ResponseEntity<Boolean> isFavorite(
            @PathVariable String placeExternalId,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        boolean isFavorite = favoriteService.isFavorite(userId, placeExternalId);
        return ResponseEntity.ok(isFavorite);
    }

    /**
     * Kullanıcının favori sayısını getir
     */
    @GetMapping("/count")
    public ResponseEntity<Long> getFavoriteCount(Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        Long count = favoriteService.getFavoriteCount(userId);
        return ResponseEntity.ok(count);
    }

    private Long getUserIdFromAuth(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new RuntimeException("Authentication required");
        }
        return (Long) authentication.getPrincipal();
    }
}

