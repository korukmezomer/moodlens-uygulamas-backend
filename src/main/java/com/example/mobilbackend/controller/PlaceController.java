package com.example.mobilbackend.controller;

import com.example.mobilbackend.dto.PlaceDetailsResponse;
import com.example.mobilbackend.dto.PlaceResponse;
import com.example.mobilbackend.entity.Place;
import com.example.mobilbackend.repository.PlaceRepository;
import com.example.mobilbackend.service.GooglePlacesService;
import com.example.mobilbackend.service.PlaceSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/places")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PlaceController {

    private final PlaceRepository placeRepository;
    private final PlaceSyncService placeSyncService;
    private final GooglePlacesService googlePlacesService;

    @GetMapping("/nearby")
    public ResponseEntity<List<PlaceResponse>> getNearbyPlaces(
            @RequestParam Double lat,
            @RequestParam Double lon,
            @RequestParam(required = false, defaultValue = "5000") Integer radius) {
        
        List<Place> places = placeRepository.findNearbyPlaces(lat, lon, radius, 20);
        
        List<PlaceResponse> responses = places.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/sync")
    public ResponseEntity<String> syncPlaces(
            @RequestParam Double lat,
            @RequestParam Double lon,
            @RequestParam(required = false, defaultValue = "5000") Integer radius) {
        
        List<Place> places = placeSyncService.syncPlacesFromOSM(lat, lon, radius);
        return ResponseEntity.ok("Synced " + places.size() + " places from OSM");
    }

    /**
     * Google Places API'den mekan detaylarını getirir
     */
    @GetMapping("/details")
    public ResponseEntity<PlaceDetailsResponse> getPlaceDetails(
            @RequestParam String placeId) {
        
        String googlePlaceId = null;
        String processedId = placeId;
        
        // place_0_ prefix'ini kaldır
        if (placeId.startsWith("place_0_")) {
            processedId = placeId.replaceFirst("place_0_", "");
        }
        
        // 1. Önce Place tablosunda external_id ile ara (orijinal placeId ile)
        Place place = placeRepository.findByExternalId(placeId).orElse(null);
        if (place == null && !placeId.equals(processedId)) {
            // place_0_ prefix'ini kaldırdıktan sonra tekrar ara
            place = placeRepository.findByExternalId(processedId).orElse(null);
            // OSM formatında ara (osm_node_ID veya osm_way_ID)
            if (place == null && processedId.matches("\\d+")) {
                place = placeRepository.findByExternalId("osm_node_" + processedId).orElse(null);
                if (place == null) {
                    place = placeRepository.findByExternalId("osm_way_" + processedId).orElse(null);
                }
            }
        }
        
        if (place != null && place.getExternalId() != null) {
            String externalId = place.getExternalId();
            if (externalId.startsWith("google_")) {
                googlePlaceId = externalId.substring(7);
            } else if (externalId.startsWith("ChIJ") || externalId.length() > 20) {
                googlePlaceId = externalId;
            } else if (externalId.startsWith("osm_")) {
                // OSM ID'si - Google Places API'den detay alınamaz
                return ResponseEntity.notFound().build();
            }
        }
        
        // 2. Place tablosunda bulunamadıysa, direkt Google Place ID olarak dene
        if (googlePlaceId == null) {
            if (processedId.startsWith("google_")) {
                googlePlaceId = processedId.substring(7);
            } else if (processedId.startsWith("ChIJ") || processedId.length() > 20) {
                // Google Place ID formatında
                googlePlaceId = processedId;
            } else if (processedId.startsWith("osm_")) {
                // OSM ID'si
                return ResponseEntity.notFound().build();
            } else if (processedId.matches("\\d+")) {
                // Sayısal ID - Place tablosunda ID ile ara
                try {
                    Long id = Long.parseLong(processedId);
                    place = placeRepository.findById(id).orElse(null);
                    if (place != null && place.getExternalId() != null) {
                        String externalId = place.getExternalId();
                        if (externalId.startsWith("google_")) {
                            googlePlaceId = externalId.substring(7);
                        } else if (externalId.startsWith("ChIJ") || externalId.length() > 20) {
                            googlePlaceId = externalId;
                        } else {
                            return ResponseEntity.notFound().build();
                        }
                    } else {
                        return ResponseEntity.notFound().build();
                    }
                } catch (NumberFormatException e) {
                    return ResponseEntity.notFound().build();
                }
            } else {
                // Geçersiz format
                return ResponseEntity.notFound().build();
            }
        }
        
        // Google Place ID boşsa
        if (googlePlaceId == null || googlePlaceId.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        
        // Google Places API'ye sorgu gönder
        PlaceDetailsResponse details = googlePlacesService.getPlaceDetails(googlePlaceId);
        if (details == null) {
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(details);
    }

    /**
     * Editör seçimi mekanları getir (Tüm kullanıcılar için)
     */
    @GetMapping("/editor-choice")
    public ResponseEntity<List<Map<String, Object>>> getEditorChoicePlaces() {
        List<Place> places = placeRepository.findByIsEditorChoiceTrue();
        List<Map<String, Object>> responses = places.stream()
                .map(this::mapToResponseWithExternalId)
                .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    private PlaceResponse mapToResponse(Place place) {
        return PlaceResponse.builder()
                .id(place.getId())
                .name(place.getName())
                .description(place.getDescription())
                .address(place.getAddress())
                .latitude(place.getLatitude())
                .longitude(place.getLongitude())
                .tags(place.getTags())
                .rating(place.getRating())
                .openHours(place.getOpenHours())
                .build();
    }
    
    // PlaceResponse'a externalId eklemek için Map kullan
    private Map<String, Object> mapToResponseWithExternalId(Place place) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", place.getId());
        response.put("name", place.getName());
        response.put("description", place.getDescription());
        response.put("address", place.getAddress());
        response.put("latitude", place.getLatitude());
        response.put("longitude", place.getLongitude());
        response.put("tags", place.getTags());
        response.put("rating", place.getRating());
        response.put("openHours", place.getOpenHours());
        response.put("externalId", place.getExternalId());
        return response;
    }
}

