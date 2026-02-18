package com.example.mobilbackend.service;

import com.example.mobilbackend.entity.Place;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * External API'lerden (Biletin, OpenStreetMap) mekan verilerini çeken servis
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExternalPlaceService {

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    // Biletin API - Örnek entegrasyon (gerçek API dokümantasyonuna göre düzenlenmelidir)
    // Alternatifler: Eventbrite API, Ticketmaster API, veya sadece OSM kullanılabilir
    @Value("${biletin.api.url:https://api.biletin.com}")
    private String biletinApiUrl;

    @Value("${biletin.api.key:}")
    private String biletinApiKey;

    @Value("${osm.overpass.url:https://overpass-api.de/api/interpreter}")
    private String overpassUrl;

    /**
     * Etkinlik önerileri getirir (mutlu durumlar için)
     * NOT: Biletin API örnek bir entegrasyondur. Gerçek API dokümantasyonuna göre düzenlenmelidir.
     * Alternatifler: Eventbrite API, Ticketmaster API, veya sadece OSM kullanılabilir.
     */
    public List<Place> getEventsFromBiletin(Double latitude, Double longitude, Integer radiusKm) {
        // API key yoksa boş liste döndür - OSM kullanılacak
        if (biletinApiKey == null || biletinApiKey.isEmpty()) {
            log.info("Biletin API key not configured, using OSM for events instead");
            return new ArrayList<>();
        }

        log.info("Fetching events from Biletin API for lat: {}, lon: {}, radius: {}km", 
                latitude, longitude, radiusKm);

        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(biletinApiUrl)
                    .build();

            // Biletin API endpoint'i (örnek - gerçek API dokümantasyonuna göre düzenlenmeli)
            String response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/events")
                            .queryParam("lat", latitude)
                            .queryParam("lon", longitude)
                            .queryParam("radius", radiusKm)
                            .queryParam("limit", 20)
                            .build())
                    .header("Authorization", "Bearer " + biletinApiKey)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(10))
                    .onErrorReturn("")
                    .block();

            if (response == null || response.isEmpty()) {
                log.warn("Empty response from Biletin API");
                return new ArrayList<>();
            }

            JsonNode root = objectMapper.readTree(response);
            JsonNode events = root.get("events");

            if (events == null || !events.isArray()) {
                log.warn("No events found in Biletin API response");
                return new ArrayList<>();
            }

            List<Place> places = new ArrayList<>();
            for (JsonNode event : events) {
                try {
                    Place place = parseBiletinEvent(event);
                    if (place != null) {
                        places.add(place);
                    }
                } catch (Exception e) {
                    log.error("Error parsing Biletin event: {}", e.getMessage());
                }
            }

            log.info("Fetched {} events from Biletin API", places.size());
            return places;

        } catch (Exception e) {
            log.error("Error fetching events from Biletin API: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * OpenStreetMap'den mekan önerileri getirir (kafe, park, vb.)
     */
    public List<Place> getPlacesFromOSM(Double latitude, Double longitude, Integer radiusMeters, 
                                       List<String> placeTypes) {
        log.info("Fetching places from OSM for lat: {}, lon: {}, radius: {}m, types: {}", 
                latitude, longitude, radiusMeters, placeTypes);

        // Overpass QL sorgusu oluştur
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("[out:json][timeout:25];\n(\n");

        // Place types'a göre sorgu oluştur
        for (String type : placeTypes) {
            switch (type.toLowerCase()) {
                case "cafe", "kafe":
                    queryBuilder.append(String.format(
                            "  node[\"amenity\"=\"cafe\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    queryBuilder.append(String.format(
                            "  way[\"amenity\"=\"cafe\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    break;
                case "park":
                    queryBuilder.append(String.format(
                            "  node[\"leisure\"=\"park\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    queryBuilder.append(String.format(
                            "  way[\"leisure\"=\"park\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    break;
                case "restaurant", "restoran":
                    queryBuilder.append(String.format(
                            "  node[\"amenity\"=\"restaurant\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    queryBuilder.append(String.format(
                            "  way[\"amenity\"=\"restaurant\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    break;
                case "museum", "müze":
                    queryBuilder.append(String.format(
                            "  node[\"tourism\"=\"museum\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    queryBuilder.append(String.format(
                            "  way[\"tourism\"=\"museum\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    break;
                case "theatre", "tiyatro":
                    queryBuilder.append(String.format(
                            "  node[\"amenity\"=\"theatre\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    queryBuilder.append(String.format(
                            "  way[\"amenity\"=\"theatre\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    break;
                case "cinema", "sinema":
                    queryBuilder.append(String.format(
                            "  node[\"amenity\"=\"cinema\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    queryBuilder.append(String.format(
                            "  way[\"amenity\"=\"cinema\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    break;
                case "gallery", "galeri":
                    queryBuilder.append(String.format(
                            "  node[\"tourism\"=\"gallery\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    queryBuilder.append(String.format(
                            "  way[\"tourism\"=\"gallery\"](around:%d,%f,%f);\n",
                            radiusMeters, latitude, longitude));
                    break;
            }
        }

        queryBuilder.append(");\n");
        queryBuilder.append("out center;");

        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(overpassUrl)
                    .build();

            String response = webClient.post()
                    .bodyValue(queryBuilder.toString())
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(30))
                    .onErrorReturn("")
                    .block();

            if (response == null || response.isEmpty()) {
                log.warn("Empty response from OSM Overpass API");
                return new ArrayList<>();
            }

            log.debug("OSM API response length: {} chars", response.length());
            
            JsonNode root = objectMapper.readTree(response);
            JsonNode elements = root.get("elements");

            if (elements == null || !elements.isArray()) {
                log.warn("No elements found in OSM response. Response: {}", response.substring(0, Math.min(500, response.length())));
                return new ArrayList<>();
            }
            
            log.info("OSM API returned {} elements", elements.size());

            List<Place> places = new ArrayList<>();
            int parseErrors = 0;
            for (JsonNode element : elements) {
                try {
                    Place place = parseOSMElement(element);
                    if (place != null) {
                        places.add(place);
                    } else {
                        parseErrors++;
                    }
                } catch (Exception e) {
                    log.error("Error parsing OSM element: {}", e.getMessage());
                    parseErrors++;
                }
            }

            log.info("Fetched {} places from OSM ({} parse errors)", places.size(), parseErrors);
            return places;

        } catch (Exception e) {
            log.error("Error fetching places from OSM: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Biletin event'ini Place entity'sine dönüştürür
     */
    private Place parseBiletinEvent(JsonNode event) {
        try {
            String name = event.get("name").asText();
            String description = event.has("description") 
                    ? event.get("description").asText() 
                    : null;
            
            JsonNode location = event.get("location");
            if (location == null) {
                return null;
            }
            
            Double latitude = location.has("latitude") 
                    ? location.get("latitude").asDouble() 
                    : null;
            Double longitude = location.has("longitude") 
                    ? location.get("longitude").asDouble() 
                    : null;
            
            if (latitude == null || longitude == null) {
                return null;
            }

            String address = location.has("address") 
                    ? location.get("address").asText() 
                    : null;

            List<String> tags = new ArrayList<>();
            tags.add("event");
            tags.add("etkinlik");
            if (event.has("category")) {
                tags.add(event.get("category").asText().toLowerCase());
            }

            Float rating = event.has("rating") 
                    ? (float) event.get("rating").asDouble() 
                    : null;

            return Place.builder()
                    .externalId("biletin_" + event.get("id").asText())
                    .name(name)
                    .description(description)
                    .latitude(latitude)
                    .longitude(longitude)
                    .address(address)
                    .tags(tags)
                    .rating(rating)
                    .build();

        } catch (Exception e) {
            log.error("Error parsing Biletin event: {}", e.getMessage());
            return null;
        }
    }

    /**
     * OSM element'ini Place entity'sine dönüştürür
     */
    private Place parseOSMElement(JsonNode element) {
        try {
            JsonNode tags = element.get("tags");
            if (tags == null) {
                return null;
            }

            // İsim için birden fazla alanı kontrol et
            String name = null;
            
            // Öncelik sırası: name > name:tr > official_name > alt_name > brand
            if (tags.has("name") && !tags.get("name").asText().trim().isEmpty()) {
                name = tags.get("name").asText().trim();
            } else if (tags.has("name:tr") && !tags.get("name:tr").asText().trim().isEmpty()) {
                name = tags.get("name:tr").asText().trim();
            } else if (tags.has("official_name") && !tags.get("official_name").asText().trim().isEmpty()) {
                name = tags.get("official_name").asText().trim();
            } else if (tags.has("alt_name") && !tags.get("alt_name").asText().trim().isEmpty()) {
                name = tags.get("alt_name").asText().trim();
            } else if (tags.has("brand") && !tags.get("brand").asText().trim().isEmpty()) {
                name = tags.get("brand").asText().trim();
            }
            
            // İsmi olmayan mekanları atla - kullanıcıya "İsimsiz Mekan" göstermek anlamsız
            if (name == null || name.isEmpty()) {
                log.debug("Skipping OSM element without name: {}", element.get("id"));
                return null;
            }

            // Koordinatları al
            Double latitude = null;
            Double longitude = null;

            if (element.has("lat") && element.has("lon")) {
                // Node
                latitude = element.get("lat").asDouble();
                longitude = element.get("lon").asDouble();
            } else if (element.has("center")) {
                // Way
                JsonNode center = element.get("center");
                latitude = center.get("lat").asDouble();
                longitude = center.get("lon").asDouble();
            }

            if (latitude == null || longitude == null) {
                return null;
            }

            String address = tags.has("addr:full") 
                    ? tags.get("addr:full").asText()
                    : (tags.has("addr:street") 
                            ? tags.get("addr:street").asText() 
                            : null);

            List<String> placeTags = new ArrayList<>();
            if (tags.has("amenity")) {
                placeTags.add(tags.get("amenity").asText());
            }
            if (tags.has("leisure")) {
                placeTags.add(tags.get("leisure").asText());
            }
            if (tags.has("tourism")) {
                placeTags.add(tags.get("tourism").asText());
            }
            if (tags.has("shop")) {
                placeTags.add(tags.get("shop").asText());
            }

            return Place.builder()
                    .externalId("osm_" + element.get("id").asText())
                    .name(name)
                    .address(address)
                    .latitude(latitude)
                    .longitude(longitude)
                    .tags(placeTags)
                    .build();

        } catch (Exception e) {
            log.error("Error parsing OSM element: {}", e.getMessage());
            return null;
        }
    }
}

