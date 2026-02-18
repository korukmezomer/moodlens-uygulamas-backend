package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.PlaceDetailsResponse;
import com.example.mobilbackend.entity.Place;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Google Places API entegrasyonu
 * Yakındaki mekanları (kafe, restoran, park, vb.) çeker
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GooglePlacesService {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${google.places.api.key:}")
    private String googleApiKey;
    
    @PostConstruct
    public void init() {
        log.info("==========================================");
        log.info("==== GOOGLE PLACES API INITIALIZATION ====");
        log.info("Raw API Key value: {}", googleApiKey != null ? "SET" : "NULL");
        log.info("API Key length: {}", googleApiKey != null ? googleApiKey.length() : 0);
        log.info("API Key configured: {}", isConfigured());
        if (isConfigured()) {
            log.info("✅ API Key is VALID");
            log.info("API Key preview: {}...{}", 
                    googleApiKey.substring(0, Math.min(10, googleApiKey.length())),
                    googleApiKey.substring(Math.max(0, googleApiKey.length() - 4)));
        } else {
            log.error("❌❌❌ GOOGLE PLACES API KEY IS NOT CONFIGURED! ❌❌❌");
            log.error("❌ Raw value: '{}'", googleApiKey);
            log.error("❌ Please set google.places.api.key in application.properties");
            log.error("❌ Current value from @Value: {}", googleApiKey);
        }
        log.info("==========================================");
    }

    private static final String PLACES_API_URL = "https://maps.googleapis.com/maps/api/place";

    // Duygu durumuna göre mekan türleri eşleştirmesi
    private static final Map<String, List<String>> EMOTION_TO_PLACE_TYPES = new HashMap<>() {{
        // Mutlu - Eğlence ve sosyal mekanlar (DAHA FAZLA TÜR)
        put("happy", List.of(
            "restaurant", "cafe", "bar", "night_club", "movie_theater", 
            "bowling_alley", "shopping_mall", "bakery", "ice_cream_shop",
            "amusement_park", "casino", "karaoke"
        ));
        
        // Üzgün - Sakin, huzurlu ve rahatlatıcı mekanlar (DAHA FAZLA TÜR)
        put("sad", List.of(
            "park", "spa", "cafe", "library", "book_store", 
            "art_gallery", "museum", "aquarium", "botanical_garden",
            "church", "meditation_center"
        ));
        
        // Kızgın - Stres atma ve enerji harcama mekanları (DAHA FAZLA TÜR)
        put("angry", List.of(
            "gym", "park", "spa", "bowling_alley", "stadium",
            "sports_complex", "swimming_pool", "boxing_gym",
            "climbing_gym", "running_track"
        ));
        
        // Korkmuş - Güvenli, sakin ve konforlu mekanlar (DAHA FAZLA TÜR)
        put("fearful", List.of(
            "cafe", "library", "book_store", "museum", "park",
            "church", "home_goods_store", "pet_store", "florist"
        ));
        
        // İğrenmiş - Temiz, rahatlatıcı ve ferahlatıcı mekanlar (DAHA FAZLA TÜR)
        put("disgusted", List.of(
            "spa", "park", "cafe", "restaurant", "beauty_salon",
            "botanical_garden", "aquarium", "pharmacy"
        ));
        
        // Şaşırmış - Keşfedilecek ve ilginç mekanlar (DAHA FAZLA TÜR)
        put("surprised", List.of(
            "tourist_attraction", "museum", "art_gallery", "zoo", "aquarium",
            "amusement_park", "planetarium", "science_museum",
            "landmark", "castle", "monument"
        ));
        
        // Nötr - Genel ve popüler mekanlar (DAHA FAZLA TÜR)
        put("neutral", List.of(
            "cafe", "restaurant", "park", "shopping_mall", "movie_theater",
            "library", "bookstore", "bakery", "supermarket"
        ));
    }};

    /**
     * Emotion'a göre place types listesini döndürür (RecommendationService için)
     */
    public List<String> getEmotionPlaceTypes(String emotion) {
        return EMOTION_TO_PLACE_TYPES.getOrDefault(
            emotion.toLowerCase(), 
            EMOTION_TO_PLACE_TYPES.get("neutral")
        );
    }

    /**
     * API key'in yapılandırılıp yapılandırılmadığını kontrol eder
     */
    public boolean isConfigured() {
        if (googleApiKey == null || googleApiKey.isEmpty()) {
            log.error("❌ Google Places API key is NULL or EMPTY!");
            return false;
        }
        
        if (googleApiKey.equals("your-api-key-here") || 
            googleApiKey.length() < 30) { // API key'ler genelde 39+ karakter
            log.error("❌ Google Places API key appears to be invalid (too short or placeholder)!");
            log.error("❌ Key length: {}", googleApiKey.length());
            return false;
        }
        
        log.info("✅ Google Places API key is configured (length: {})", googleApiKey.length());
        return true;
    }

    /**
     * Duygu durumuna göre yakındaki mekanları getirir
     */
    public List<Place> getNearbyPlacesByEmotion(String emotion, Double latitude, Double longitude, Integer radiusMeters) {
        if (!isConfigured()) {
            log.warn("Google Places API key not configured, skipping Google Places search");
            return new ArrayList<>();
        }

        List<String> placeTypes = EMOTION_TO_PLACE_TYPES.getOrDefault(
            emotion.toLowerCase(), 
            EMOTION_TO_PLACE_TYPES.get("neutral")
        );

        log.info("==== GOOGLE PLACES API REQUEST ====");
        log.info("Emotion: {}", emotion);
        log.info("Place Types: {}", placeTypes);
        log.info("Location: {},{}", latitude, longitude);
        log.info("Radius: {}m", radiusMeters);

        List<Place> allPlaces = new ArrayList<>();
        Set<String> seenPlaceIds = new HashSet<>(); // Duplicate kontrolü

        // Her mekan türü için ayrı ayrı sorgula
        int apiCallCount = 0;
        int maxApiCalls = Math.min(placeTypes.size(), 10); // Maksimum 10 API çağrısı
        int targetPlaces = 50; // Hedef: 50 mekan
        
        for (String placeType : placeTypes) {
            if (apiCallCount >= maxApiCalls) {
                log.info("Reached max API calls limit ({})", maxApiCalls);
                break;
            }
            
            if (allPlaces.size() >= targetPlaces) {
                log.info("Reached target places limit ({})", targetPlaces);
                break;
            }
            
            apiCallCount++;
            try {
                log.info("API Call #{}: Fetching {} places...", apiCallCount, placeType);
                List<Place> places = searchNearbyPlaces(latitude, longitude, radiusMeters, placeType);
                log.info("API Call #{}: Got {} places for type {}", apiCallCount, places.size(), placeType);
                
                // Duplicate'leri filtrele
                int beforeSize = allPlaces.size();
                for (Place place : places) {
                    if (place.getExternalId() != null && !seenPlaceIds.contains(place.getExternalId())) {
                        seenPlaceIds.add(place.getExternalId());
                        allPlaces.add(place);
                    }
                }
                log.info("Added {} new unique places (before: {}, after: {})", 
                        allPlaces.size() - beforeSize, beforeSize, allPlaces.size());
                
                // Rate limiting için küçük bir bekleme (Google API rate limit için)
                if (apiCallCount < placeTypes.size()) {
                    Thread.sleep(300); // 300ms bekleme
                }
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("❌ Interrupted while fetching places for type {}", placeType);
                break;
            } catch (Exception e) {
                log.error("❌ Error fetching places for type {}: {}", placeType, e.getMessage());
                // Hata olsa bile devam et
            }
        }
        
        // Eğer yeterli mekan bulunamadıysa, radius'u artırarak tekrar dene
        if (allPlaces.size() < 20 && radiusMeters < 10000) {
            log.info("⚠️ Only found {} places, trying with larger radius ({}m -> {}m)", 
                    allPlaces.size(), radiusMeters, radiusMeters * 2);
            
            int extendedRadius = Math.min(radiusMeters * 2, 10000); // Maksimum 10km
            for (String placeType : placeTypes.subList(0, Math.min(5, placeTypes.size()))) {
                if (allPlaces.size() >= 30) break;
                
                try {
                    List<Place> places = searchNearbyPlaces(latitude, longitude, extendedRadius, placeType);
                    for (Place place : places) {
                        if (place.getExternalId() != null && !seenPlaceIds.contains(place.getExternalId())) {
                            seenPlaceIds.add(place.getExternalId());
                            allPlaces.add(place);
                        }
                    }
                    Thread.sleep(300);
                } catch (Exception e) {
                    log.error("Error fetching with extended radius: {}", e.getMessage());
                }
            }
        }

        log.info("==== GOOGLE PLACES API RESULT: {} UNIQUE PLACES ====", allPlaces.size());
        return allPlaces;
    }

    /**
     * Google Places Nearby Search API'yi kullanarak yakındaki mekanları arar
     */
    public List<Place> searchNearbyPlaces(Double latitude, Double longitude, Integer radiusMeters, String placeType) {
        if (!isConfigured()) {
            log.warn("Google Places API key not configured");
            return new ArrayList<>();
        }

        log.info("🔍 Searching nearby places: type={}, lat={}, lon={}, radius={}", 
                placeType, latitude, longitude, radiusMeters);

        try {
            log.debug("Building WebClient for Google Places API...");
            WebClient webClient = webClientBuilder
                    .baseUrl(PLACES_API_URL)
                    .build();

            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/nearbysearch/json")
                            .queryParam("location", latitude + "," + longitude)
                            .queryParam("radius", radiusMeters)
                            .queryParam("type", placeType)
                            .queryParam("key", googleApiKey)
                            .queryParam("language", "tr") // Türkçe sonuçlar
                            .build())
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .onErrorReturn("")
                    .block();

            if (response == null || response.isEmpty()) {
                log.error("❌ Empty response from Google Places API for type: {}", placeType);
                return new ArrayList<>();
            }

            log.debug("✅ Got response from Google Places API (length: {})", response.length());

            JsonNode root = objectMapper.readTree(response);
            String status = root.has("status") ? root.get("status").asText() : "UNKNOWN";
            
            log.info("Google Places API Status: {}", status);

            if (!"OK".equals(status) && !"ZERO_RESULTS".equals(status)) {
                log.error("❌ Google Places API error: {} for type: {}", status, placeType);
                if (root.has("error_message")) {
                    log.error("Error message: {}", root.get("error_message").asText());
                }
                if (root.has("html_attributions")) {
                    log.debug("HTML attributions present in response");
                }
                return new ArrayList<>();
            }

            JsonNode results = root.get("results");
            if (results == null || !results.isArray()) {
                log.warn("⚠️ No results array found for type: {}", placeType);
                return new ArrayList<>();
            }
            
            log.info("Found {} results in API response for type: {}", results.size(), placeType);

            List<Place> places = new ArrayList<>();
            int parsedCount = 0;
            int skippedCount = 0;
            
            for (JsonNode result : results) {
                try {
                    Place place = parseGooglePlace(result, placeType);
                    if (place != null) {
                        places.add(place);
                        parsedCount++;
                    } else {
                        skippedCount++;
                    }
                } catch (Exception e) {
                    log.error("❌ Error parsing Google Place: {}", e.getMessage());
                    skippedCount++;
                }
            }

            log.info("✅ Parsed {} places, skipped {} for type: {} (success rate: {}%)", 
                    parsedCount, skippedCount, placeType, 
                    results.size() > 0 ? (parsedCount * 100 / results.size()) : 0);
            return places;

        } catch (Exception e) {
            log.error("Error fetching places from Google Places API: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Google Place Text Search API'yi kullanarak mekan arar
     */
    public List<Place> textSearchPlaces(String query, Double latitude, Double longitude, Integer radiusMeters) {
        if (!isConfigured()) {
            log.warn("Google Places API key not configured");
            return new ArrayList<>();
        }

        log.info("Text searching places: query={}, lat={}, lon={}, radius={}", 
                query, latitude, longitude, radiusMeters);

        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(PLACES_API_URL)
                    .build();

            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/textsearch/json")
                            .queryParam("query", query)
                            .queryParam("location", latitude + "," + longitude)
                            .queryParam("radius", radiusMeters)
                            .queryParam("key", googleApiKey)
                            .queryParam("language", "tr")
                            .build())
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .onErrorReturn("")
                    .block();

            if (response == null || response.isEmpty()) {
                log.warn("Empty response from Google Places Text Search API");
                return new ArrayList<>();
            }

            JsonNode root = objectMapper.readTree(response);
            String status = root.has("status") ? root.get("status").asText() : "UNKNOWN";

            if (!"OK".equals(status) && !"ZERO_RESULTS".equals(status)) {
                log.warn("Google Places API error: {}", status);
                return new ArrayList<>();
            }

            JsonNode results = root.get("results");
            if (results == null || !results.isArray()) {
                return new ArrayList<>();
            }

            List<Place> places = new ArrayList<>();
            for (JsonNode result : results) {
                try {
                    Place place = parseGooglePlace(result, null);
                    if (place != null) {
                        places.add(place);
                    }
                } catch (Exception e) {
                    log.error("Error parsing Google Place: {}", e.getMessage());
                }
            }

            log.info("Found {} places for query: {}", places.size(), query);
            return places;

        } catch (Exception e) {
            log.error("Error text searching from Google Places API: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Google Places API sonucunu Place entity'sine dönüştürür
     */
    private Place parseGooglePlace(JsonNode result, String placeType) {
        try {
            String placeId = result.has("place_id") ? result.get("place_id").asText() : null;
            String name = result.has("name") ? result.get("name").asText().trim() : null;
            
            // İsmi olmayan veya geçersiz mekanları atla
            if (name == null || name.isEmpty()) {
                log.debug("Skipping Google Place without name: {}", placeId);
                return null;
            }
            
            // "İsimsiz Mekan", "Unnamed Place" gibi geçersiz isimleri filtrele
            String nameLower = name.toLowerCase();
            if (nameLower.equals("isimsiz mekan") || 
                nameLower.equals("unnamed place") ||
                nameLower.equals("unnamed") ||
                nameLower.trim().isEmpty()) {
                log.debug("Skipping Google Place with invalid name: {}", name);
                return null;
            }

            JsonNode geometry = result.get("geometry");
            if (geometry == null || !geometry.has("location")) {
                return null;
            }

            JsonNode location = geometry.get("location");
            Double latitude = location.get("lat").asDouble();
            Double longitude = location.get("lng").asDouble();

            String address = result.has("vicinity") 
                    ? result.get("vicinity").asText() 
                    : (result.has("formatted_address") 
                            ? result.get("formatted_address").asText() 
                            : null);

            Float rating = result.has("rating") 
                    ? (float) result.get("rating").asDouble() 
                    : null;

            Integer userRatingsTotal = result.has("user_ratings_total") 
                    ? result.get("user_ratings_total").asInt() 
                    : null;

            // Tags oluştur
            List<String> tags = new ArrayList<>();
            if (result.has("types") && result.get("types").isArray()) {
                for (JsonNode type : result.get("types")) {
                    String typeStr = type.asText();
                    // Genel türleri atla
                    if (!typeStr.equals("point_of_interest") && !typeStr.equals("establishment")) {
                        tags.add(translatePlaceType(typeStr));
                    }
                }
            }

            // Açık/Kapalı durumu
            Boolean isOpen = null;
            if (result.has("opening_hours") && result.get("opening_hours").has("open_now")) {
                isOpen = result.get("opening_hours").get("open_now").asBoolean();
            }

            // Fiyat seviyesi (0-4)
            Integer priceLevel = result.has("price_level") 
                    ? result.get("price_level").asInt() 
                    : null;

            // Description oluştur
            StringBuilder description = new StringBuilder();
            if (rating != null) {
                description.append("⭐ ").append(String.format("%.1f", rating));
                if (userRatingsTotal != null) {
                    description.append(" (").append(userRatingsTotal).append(" değerlendirme)");
                }
            }
            if (isOpen != null) {
                description.append(isOpen ? " • 🟢 Açık" : " • 🔴 Kapalı");
            }
            if (priceLevel != null) {
                description.append(" • ").append("₺".repeat(priceLevel + 1));
            }

            return Place.builder()
                    .externalId("google_" + placeId)
                    .name(name)
                    .description(description.length() > 0 ? description.toString() : null)
                    .latitude(latitude)
                    .longitude(longitude)
                    .address(address)
                    .tags(tags)
                    .rating(rating)
                    .build();

        } catch (Exception e) {
            log.error("Error parsing Google Place result: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Google Place Details API'yi kullanarak mekan detaylarını getirir
     */
    public PlaceDetailsResponse getPlaceDetails(String placeId) {
        if (!isConfigured()) {
            log.warn("Google Places API key not configured");
            return null;
        }

        log.info("🔍 Fetching place details for: {}", placeId);

        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(PLACES_API_URL)
                    .build();

            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/details/json")
                            .queryParam("place_id", placeId)
                            .queryParam("fields", "name,rating,user_ratings_total,formatted_address,geometry,types,opening_hours,price_level,photos,reviews,website,formatted_phone_number,international_phone_number")
                            .queryParam("key", googleApiKey)
                            .queryParam("language", "tr")
                            .build())
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .onErrorReturn("")
                    .block();

            if (response == null || response.isEmpty()) {
                log.error("❌ Empty response from Google Places Details API");
                return null;
            }

            JsonNode root = objectMapper.readTree(response);
            String status = root.has("status") ? root.get("status").asText() : "UNKNOWN";
            
            if (!"OK".equals(status)) {
                log.error("❌ Google Places Details API error: {}", status);
                if (root.has("error_message")) {
                    log.error("Error message: {}", root.get("error_message").asText());
                }
                return null;
            }

            JsonNode result = root.get("result");
            if (result == null) {
                log.warn("⚠️ No result found in API response");
                return null;
            }

            return parsePlaceDetails(result);

        } catch (Exception e) {
            log.error("Error fetching place details from Google Places API: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Google Place Details API response'unu parse eder
     */
    private PlaceDetailsResponse parsePlaceDetails(JsonNode result) {
        try {
            String name = result.has("name") ? result.get("name").asText() : null;
            String address = result.has("formatted_address") 
                    ? result.get("formatted_address").asText() 
                    : null;
            
            JsonNode geometry = result.get("geometry");
            Double latitude = null;
            Double longitude = null;
            if (geometry != null && geometry.has("location")) {
                JsonNode location = geometry.get("location");
                latitude = location.get("lat").asDouble();
                longitude = location.get("lng").asDouble();
            }

            Float rating = result.has("rating") 
                    ? (float) result.get("rating").asDouble() 
                    : null;
            
            Integer userRatingsTotal = result.has("user_ratings_total") 
                    ? result.get("user_ratings_total").asInt() 
                    : null;

            List<String> tags = new ArrayList<>();
            if (result.has("types") && result.get("types").isArray()) {
                for (JsonNode type : result.get("types")) {
                    String typeStr = type.asText();
                    if (!typeStr.equals("point_of_interest") && !typeStr.equals("establishment")) {
                        tags.add(translatePlaceType(typeStr));
                    }
                }
            }

            Boolean isOpen = null;
            if (result.has("opening_hours") && result.get("opening_hours").has("open_now")) {
                isOpen = result.get("opening_hours").get("open_now").asBoolean();
            }

            Integer priceLevel = result.has("price_level") 
                    ? result.get("price_level").asInt() 
                    : null;

            String website = result.has("website") ? result.get("website").asText() : null;
            String phone = result.has("formatted_phone_number") 
                    ? result.get("formatted_phone_number").asText() 
                    : (result.has("international_phone_number") 
                            ? result.get("international_phone_number").asText() 
                            : null);

            // Photos
            List<PlaceDetailsResponse.PlacePhoto> photos = new ArrayList<>();
            if (result.has("photos") && result.get("photos").isArray()) {
                for (JsonNode photo : result.get("photos")) {
                    String photoReference = photo.has("photo_reference") 
                            ? photo.get("photo_reference").asText() 
                            : null;
                    if (photoReference != null) {
                        // Photo URL oluştur
                        String photoUrl = String.format(
                                "https://maps.googleapis.com/maps/api/place/photo?maxwidth=800&photoreference=%s&key=%s",
                                photoReference, googleApiKey);
                        
                        photos.add(PlaceDetailsResponse.PlacePhoto.builder()
                                .photoReference(photoReference)
                                .url(photoUrl)
                                .width(photo.has("width") ? photo.get("width").asInt() : null)
                                .height(photo.has("height") ? photo.get("height").asInt() : null)
                                .build());
                    }
                }
            }

            // Reviews
            List<PlaceDetailsResponse.PlaceReview> reviews = new ArrayList<>();
            if (result.has("reviews") && result.get("reviews").isArray()) {
                for (JsonNode review : result.get("reviews")) {
                    reviews.add(PlaceDetailsResponse.PlaceReview.builder()
                            .authorName(review.has("author_name") ? review.get("author_name").asText() : null)
                            .authorUrl(review.has("author_url") ? review.get("author_url").asText() : null)
                            .profilePhotoUrl(review.has("profile_photo_url") ? review.get("profile_photo_url").asText() : null)
                            .rating(review.has("rating") ? review.get("rating").asInt() : null)
                            .relativeTimeDescription(review.has("relative_time_description") ? review.get("relative_time_description").asText() : null)
                            .text(review.has("text") ? review.get("text").asText() : null)
                            .time(review.has("time") ? review.get("time").asLong() : null)
                            .build());
                }
            }

            return PlaceDetailsResponse.builder()
                    .name(name)
                    .address(address)
                    .latitude(latitude)
                    .longitude(longitude)
                    .tags(tags)
                    .rating(rating)
                    .userRatingsTotal(userRatingsTotal)
                    .isOpen(isOpen)
                    .priceLevel(priceLevel)
                    .website(website)
                    .phone(phone)
                    .photos(photos)
                    .reviews(reviews)
                    .externalId(result.has("place_id") ? result.get("place_id").asText() : null)
                    .build();

        } catch (Exception e) {
            log.error("Error parsing Google Place Details: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Google Place türünü Türkçe'ye çevirir
     */
    private String translatePlaceType(String type) {
        return switch (type) {
            case "restaurant" -> "Restoran";
            case "cafe" -> "Kafe";
            case "bar" -> "Bar";
            case "night_club" -> "Gece Kulübü";
            case "movie_theater" -> "Sinema";
            case "amusement_park" -> "Eğlence Parkı";
            case "bowling_alley" -> "Bowling";
            case "park" -> "Park";
            case "spa" -> "Spa";
            case "gym" -> "Spor Salonu";
            case "library" -> "Kütüphane";
            case "book_store" -> "Kitapçı";
            case "museum" -> "Müze";
            case "art_gallery" -> "Sanat Galerisi";
            case "tourist_attraction" -> "Turistik Yer";
            case "zoo" -> "Hayvanat Bahçesi";
            case "aquarium" -> "Akvaryum";
            case "shopping_mall" -> "AVM";
            case "stadium" -> "Stadyum";
            case "church" -> "Kilise";
            case "mosque" -> "Cami";
            case "synagogue" -> "Sinagog";
            case "hospital" -> "Hastane";
            case "pharmacy" -> "Eczane";
            case "bakery" -> "Fırın";
            case "supermarket" -> "Süpermarket";
            case "clothing_store" -> "Giyim Mağazası";
            case "electronics_store" -> "Elektronik Mağazası";
            case "furniture_store" -> "Mobilya Mağazası";
            case "home_goods_store" -> "Ev Eşyası";
            case "jewelry_store" -> "Kuyumcu";
            case "shoe_store" -> "Ayakkabıcı";
            case "pet_store" -> "Pet Shop";
            case "florist" -> "Çiçekçi";
            case "hair_care" -> "Kuaför";
            case "beauty_salon" -> "Güzellik Salonu";
            case "lodging" -> "Konaklama";
            case "hotel" -> "Otel";
            case "travel_agency" -> "Seyahat Acentası";
            case "car_rental" -> "Araç Kiralama";
            case "gas_station" -> "Benzin İstasyonu";
            case "parking" -> "Otopark";
            case "atm" -> "ATM";
            case "bank" -> "Banka";
            case "post_office" -> "Postane";
            case "police" -> "Polis";
            case "fire_station" -> "İtfaiye";
            case "school" -> "Okul";
            case "university" -> "Üniversite";
            default -> type.replace("_", " ");
        };
    }
}

