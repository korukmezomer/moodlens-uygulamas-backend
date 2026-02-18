package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.PlaceVisitRequest;
import com.example.mobilbackend.dto.PlaceVisitResponse;
import com.example.mobilbackend.entity.PlaceVisit;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.PlaceVisitRepository;
import com.example.mobilbackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlaceVisitService {

    private final PlaceVisitRepository placeVisitRepository;
    private final UserRepository userRepository;

    /**
     * Kullanıcının mekan ziyaretini kaydeder
     */
    @Transactional
    public PlaceVisitResponse recordVisit(Long userId, PlaceVisitRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        PlaceVisit visit = PlaceVisit.builder()
                .user(user)
                .placeExternalId(request.getPlaceExternalId())
                .placeName(request.getPlaceName())
                .placeCategory(request.getPlaceCategory())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .rating(request.getRating())
                .review(request.getReview())
                .build();

        placeVisitRepository.save(visit);
        
        log.info("User {} visited place: {}", userId, request.getPlaceName());

        return mapToResponse(visit);
    }

    /**
     * Kullanıcının ziyaret geçmişini getirir
     */
    public List<PlaceVisitResponse> getUserVisits(Long userId) {
        List<PlaceVisit> visits = placeVisitRepository.findByUserIdOrderByVisitedAtDesc(userId);
        return visits.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Kullanıcının ziyaret geçmişini sayfalama ile getirir
     */
    public Page<PlaceVisitResponse> getUserVisitsPaginated(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "visitedAt"));
        Page<PlaceVisit> visitsPage = placeVisitRepository.findByUserId(userId, pageable);
        
        return visitsPage.map(visit -> {
            // Aynı mekana kaç kere gidildiğini hesapla
            long visitCount = placeVisitRepository
                    .findByUserIdOrderByVisitedAtDesc(userId)
                    .stream()
                    .filter(v -> v.getPlaceExternalId().equals(visit.getPlaceExternalId()))
                    .count();
            
            return PlaceVisitResponse.builder()
                    .id(visit.getId())
                    .placeExternalId(visit.getPlaceExternalId())
                    .placeName(visit.getPlaceName())
                    .placeCategory(visit.getPlaceCategory())
                    .latitude(visit.getLatitude())
                    .longitude(visit.getLongitude())
                    .visitedAt(visit.getVisitedAt())
                    .rating(visit.getRating())
                    .review(visit.getReview())
                    .visitCount((int) visitCount)
                    .build();
        });
    }

    /**
     * Kullanıcının en çok ziyaret ettiği mekanları getirir
     */
    public List<PlaceVisitResponse> getMostVisitedPlaces(Long userId, Integer limit) {
        List<PlaceVisit> visits = placeVisitRepository.findMostVisitedPlaces(userId, limit);
        return visits.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PlaceVisitResponse mapToResponse(PlaceVisit visit) {
        // Kaç kere ziyaret edildiğini hesapla
        List<PlaceVisit> allVisitsToPlace = placeVisitRepository
                .findByUserIdOrderByVisitedAtDesc(visit.getUser().getId())
                .stream()
                .filter(v -> v.getPlaceExternalId().equals(visit.getPlaceExternalId()))
                .collect(Collectors.toList());

        return PlaceVisitResponse.builder()
                .id(visit.getId())
                .placeExternalId(visit.getPlaceExternalId())
                .placeName(visit.getPlaceName())
                .placeCategory(visit.getPlaceCategory())
                .latitude(visit.getLatitude())
                .longitude(visit.getLongitude())
                .visitedAt(visit.getVisitedAt())
                .rating(visit.getRating())
                .review(visit.getReview())
                .visitCount(allVisitsToPlace.size())
                .build();
    }
}

