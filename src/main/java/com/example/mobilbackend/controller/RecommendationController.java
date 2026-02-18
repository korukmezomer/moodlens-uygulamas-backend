package com.example.mobilbackend.controller;

import com.example.mobilbackend.dto.PlaceRecommendationResponse;
import com.example.mobilbackend.dto.RecommendationFeedbackRequest;
import com.example.mobilbackend.entity.Recommendation;
import com.example.mobilbackend.repository.RecommendationRepository;
import com.example.mobilbackend.service.RecommendationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final RecommendationRepository recommendationRepository;

    @GetMapping
    public ResponseEntity<List<PlaceRecommendationResponse>> getRecommendations(
            @RequestParam Long emotionLogId,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        List<PlaceRecommendationResponse> recommendations = 
                recommendationService.getRecommendations(userId, emotionLogId);
        return ResponseEntity.ok(recommendations);
    }

    @GetMapping("/recent")
    public ResponseEntity<List<PlaceRecommendationResponse>> getRecentRecommendations(
            @RequestParam(required = false, defaultValue = "5") Integer limit,
            Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            return ResponseEntity.status(401).build();
        }
        Long userId = getUserIdFromAuth(authentication);
        List<PlaceRecommendationResponse> recommendations = 
                recommendationService.getRecentRecommendations(userId, limit);
        return ResponseEntity.ok(recommendations);
    }

    @PostMapping("/feedback")
    public ResponseEntity<String> submitFeedback(
            @Valid @RequestBody RecommendationFeedbackRequest request,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        
        Recommendation recommendation = recommendationRepository.findById(request.getRecommendationId())
                .orElseThrow(() -> new RuntimeException("Recommendation not found"));
        
        if (!recommendation.getUser().getId().equals(userId)) {
            return ResponseEntity.badRequest().build();
        }
        
        if ("clicked".equals(request.getAction())) {
            recommendation.setClicked(true);
        }
        recommendationRepository.save(recommendation);
        
        return ResponseEntity.ok("Feedback recorded");
    }

    private Long getUserIdFromAuth(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new RuntimeException("Authentication required");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof Long) {
            return (Long) principal;
        }
        throw new RuntimeException("Invalid authentication principal");
    }
}

