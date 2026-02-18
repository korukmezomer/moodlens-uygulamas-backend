package com.example.mobilbackend.controller;

import com.example.mobilbackend.dto.PlaceVisitRequest;
import com.example.mobilbackend.dto.PlaceVisitResponse;
import com.example.mobilbackend.service.PlaceVisitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/visits")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PlaceVisitController {

    private final PlaceVisitService placeVisitService;

    /**
     * Mekan ziyareti kaydet
     */
    @PostMapping
    public ResponseEntity<PlaceVisitResponse> recordVisit(
            @Valid @RequestBody PlaceVisitRequest request,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        PlaceVisitResponse response = placeVisitService.recordVisit(userId, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Kullanıcının ziyaret geçmişini getir
     */
    @GetMapping
    public ResponseEntity<List<PlaceVisitResponse>> getUserVisits(Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        List<PlaceVisitResponse> visits = placeVisitService.getUserVisits(userId);
        return ResponseEntity.ok(visits);
    }

    /**
     * Kullanıcının ziyaret geçmişini sayfalama ile getir
     */
    @GetMapping("/paginated")
    public ResponseEntity<Map<String, Object>> getUserVisitsPaginated(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        var visitsPage = placeVisitService.getUserVisitsPaginated(userId, page, size);
        
        Map<String, Object> response = new HashMap<>();
        response.put("content", visitsPage.getContent());
        response.put("totalElements", visitsPage.getTotalElements());
        response.put("totalPages", visitsPage.getTotalPages());
        response.put("currentPage", visitsPage.getNumber());
        response.put("size", visitsPage.getSize());
        response.put("hasNext", visitsPage.hasNext());
        response.put("hasPrevious", visitsPage.hasPrevious());
        
        return ResponseEntity.ok(response);
    }

    /**
     * Kullanıcının en çok ziyaret ettiği mekanları getir
     */
    @GetMapping("/favorites")
    public ResponseEntity<List<PlaceVisitResponse>> getMostVisited(
            @RequestParam(defaultValue = "10") Integer limit,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        List<PlaceVisitResponse> visits = placeVisitService.getMostVisitedPlaces(userId, limit);
        return ResponseEntity.ok(visits);
    }

    private Long getUserIdFromAuth(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new RuntimeException("Authentication required");
        }
        return (Long) authentication.getPrincipal();
    }
}

