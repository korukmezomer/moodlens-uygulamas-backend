package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.PlaceDetailsResponse;
import com.example.mobilbackend.entity.Place;
import com.example.mobilbackend.repository.PlaceRepository;
import com.example.mobilbackend.service.GooglePlacesService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminPlaceService {

    private final PlaceRepository placeRepository;
    private final GooglePlacesService googlePlacesService;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${google.places.api.key:}")
    private String googleApiKey;

    private static final String PLACES_API_URL = "https://maps.googleapis.com/maps/api/place";

    /**
     * Google Places API'den mekan arama
     */
    public List<Map<String, Object>> searchPlaces(String query, Double latitude, Double longitude, Integer radius) {
        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(PLACES_API_URL)
                    .build();

            String url = "/textsearch/json?query={query}&location={lat},{lng}&radius={radius}&key={key}";
            
            String response = webClient.get()
                    .uri(url, query, latitude, longitude, radius != null ? radius : 5000, googleApiKey)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response == null) {
                return new ArrayList<>();
            }

            JsonNode jsonNode = objectMapper.readTree(response);
            JsonNode results = jsonNode.get("results");

            if (results == null || !results.isArray()) {
                return new ArrayList<>();
            }

            List<Map<String, Object>> places = new ArrayList<>();
            for (JsonNode result : results) {
                Map<String, Object> place = new java.util.HashMap<>();
                
                place.put("placeId", result.get("place_id").asText());
                place.put("name", result.has("name") ? result.get("name").asText() : "");
                place.put("address", result.has("formatted_address") ? result.get("formatted_address").asText() : "");
                
                if (result.has("geometry") && result.get("geometry").has("location")) {
                    JsonNode location = result.get("geometry").get("location");
                    place.put("latitude", location.get("lat").asDouble());
                    place.put("longitude", location.get("lng").asDouble());
                }
                
                if (result.has("rating")) {
                    place.put("rating", result.get("rating").asDouble());
                }
                
                if (result.has("types") && result.get("types").isArray()) {
                    List<String> types = new ArrayList<>();
                    for (JsonNode type : result.get("types")) {
                        types.add(type.asText());
                    }
                    place.put("types", types);
                }
                
                if (result.has("photos") && result.get("photos").isArray() && result.get("photos").size() > 0) {
                    JsonNode photo = result.get("photos").get(0);
                    String photoReference = photo.get("photo_reference").asText();
                    place.put("photoReference", photoReference);
                }
                
                // Veritabanında var mı kontrol et
                String externalId = "google_" + result.get("place_id").asText();
                Optional<Place> existingPlace = placeRepository.findByExternalId(externalId);
                place.put("isEditorChoice", existingPlace.map(Place::getIsEditorChoice).orElse(false));
                place.put("existsInDb", existingPlace.isPresent());
                
                places.add(place);
            }

            return places;
        } catch (Exception e) {
            log.error("Google Places arama hatası: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * Mekanı editör seçimi olarak işaretle/kaldır
     */
    @Transactional
    public boolean toggleEditorChoice(String placeId) {
        try {
            // Place ID formatını düzelt
            String externalId = placeId;
            if (!externalId.startsWith("google_")) {
                externalId = "google_" + placeId;
            }

            Optional<Place> placeOpt = placeRepository.findByExternalId(externalId);
            
            if (placeOpt.isPresent()) {
                Place place = placeOpt.get();
                place.setIsEditorChoice(!place.getIsEditorChoice());
                placeRepository.save(place);
                return true;
            } else {
                // Place yoksa, Google Places API'den detayları çek ve oluştur
                // placeId'den google_ prefix'ini kaldır
                String googlePlaceId = placeId;
                if (googlePlaceId.startsWith("google_")) {
                    googlePlaceId = googlePlaceId.substring(7);
                }
                
                PlaceDetailsResponse details = googlePlacesService.getPlaceDetails(googlePlaceId);
                if (details != null) {
                    Place newPlace = Place.builder()
                            .externalId(externalId)
                            .name(details.getName())
                            .address(details.getAddress())
                            .latitude(details.getLatitude())
                            .longitude(details.getLongitude())
                            .rating(details.getRating() != null ? details.getRating().floatValue() : null)
                            .tags(details.getTags())
                            .isEditorChoice(true)
                            .build();
                    placeRepository.save(newPlace);
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            log.error("Editör seçimi değiştirme hatası: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Tüm editör seçimi mekanları getir
     */
    public List<Place> getEditorChoicePlaces() {
        return placeRepository.findByIsEditorChoiceTrue();
    }
}

