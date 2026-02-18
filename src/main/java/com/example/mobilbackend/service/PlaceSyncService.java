package com.example.mobilbackend.service;

import com.example.mobilbackend.entity.Place;
import com.example.mobilbackend.repository.PlaceRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlaceSyncService {

    private final PlaceRepository placeRepository;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Value("${osm.overpass.url:https://overpass-api.de/api/interpreter}")
    private String overpassUrl;

    @Value("${osm.overpass.timeout:30000}")
    private int timeout;

    @Value("${osm.sync.default-radius:5000}")
    private int defaultRadius;

    /**
     * OSM Overpass API'den belirli bir konum etrafındaki mekanları çeker
     */
    @CacheEvict(value = "places", allEntries = true)
    public List<Place> syncPlacesFromOSM(Double latitude, Double longitude, Integer radiusMeters) {
        if (radiusMeters == null) {
            radiusMeters = defaultRadius;
        }

        log.info("Syncing places from OSM for lat: {}, lon: {}, radius: {}m", latitude, longitude, radiusMeters);

        // Overpass QL sorgusu - kafe, park, restoran, bar, spa, yoga, bookstore gibi yerler
        String overpassQuery = String.format("""
            [out:json][timeout:25];
            (
              node["amenity"~"^(cafe|restaurant|bar|fast_food|pub|ice_cream)$"](around:%d,%f,%f);
              node["leisure"~"^(park|fitness_centre|sports_centre|swimming_pool)$"](around:%d,%f,%f);
              node["shop"~"^(bookstore|clothes|supermarket)$"](around:%d,%f,%f);
              node["tourism"~"^(museum|gallery|theatre|cinema)$"](around:%d,%f,%f);
              way["amenity"~"^(cafe|restaurant|bar|fast_food|pub|ice_cream)$"](around:%d,%f,%f);
              way["leisure"~"^(park|fitness_centre|sports_centre|swimming_pool)$"](around:%d,%f,%f);
              way["shop"~"^(bookstore|clothes|supermarket)$"](around:%d,%f,%f);
              way["tourism"~"^(museum|gallery|theatre|cinema)$"](around:%d,%f,%f);
            );
            out center;
            """, radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude,
                radiusMeters, latitude, longitude);

        try {
            WebClient webClient = webClientBuilder
                    .baseUrl(overpassUrl)
                    .build();

            String response = webClient.post()
                    .bodyValue(overpassQuery)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofMillis(timeout))
                    .block();

            if (response == null || response.isEmpty()) {
                log.warn("Empty response from Overpass API");
                return new ArrayList<>();
            }

            JsonNode root = objectMapper.readTree(response);
            JsonNode elements = root.get("elements");

            if (elements == null || !elements.isArray()) {
                log.warn("No elements found in Overpass API response");
                return new ArrayList<>();
            }

            List<Place> places = new ArrayList<>();
            int savedCount = 0;
            int updatedCount = 0;

            for (JsonNode element : elements) {
                try {
                    Place place = parseOSMElement(element);
                    if (place != null) {
                        // External ID'ye göre kontrol et
                        Optional<Place> existing = placeRepository.findByExternalId(place.getExternalId());
                        if (existing.isPresent()) {
                            Place existingPlace = existing.get();
                            // Güncelle
                            existingPlace.setName(place.getName());
                            existingPlace.setAddress(place.getAddress());
                            existingPlace.setLatitude(place.getLatitude());
                            existingPlace.setLongitude(place.getLongitude());
                            existingPlace.setTags(place.getTags());
                            existingPlace.setRating(place.getRating());
                            placeRepository.save(existingPlace);
                            updatedCount++;
                        } else {
                            placeRepository.save(place);
                            savedCount++;
                        }
                        places.add(place);
                    }
                } catch (Exception e) {
                    log.error("Error parsing OSM element: {}", e.getMessage(), e);
                }
            }

            log.info("OSM sync completed. Saved: {}, Updated: {}, Total: {}", savedCount, updatedCount, places.size());
            return places;

        } catch (Exception e) {
            log.error("Error syncing places from OSM: {}", e.getMessage(), e);
            return new ArrayList<>();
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

            // Koordinatları al
            Double lat = null;
            Double lon = null;

            if (element.has("lat") && element.has("lon")) {
                // Node için
                lat = element.get("lat").asDouble();
                lon = element.get("lon").asDouble();
            } else if (element.has("center")) {
                // Way için center kullan
                JsonNode center = element.get("center");
                lat = center.get("lat").asDouble();
                lon = center.get("lon").asDouble();
            }

            if (lat == null || lon == null) {
                return null;
            }

            // İsim
            String name = getTagValue(tags, "name");
            if (name == null || name.isEmpty()) {
                // İsim yoksa atla
                return null;
            }

            // External ID (OSM ID)
            String externalId = "osm_" + element.get("type").asText() + "_" + element.get("id").asLong();

            // Adres
            String address = buildAddress(tags);

            // Tags listesi
            List<String> placeTags = extractPlaceTags(tags);

            // Rating (OSM'de genelde yok, null bırak)
            Float rating = null;

            Place place = Place.builder()
                    .externalId(externalId)
                    .name(name)
                    .description(getTagValue(tags, "description"))
                    .address(address)
                    .latitude(lat)
                    .longitude(lon)
                    .tags(placeTags)
                    .rating(rating)
                    .build();

            return place;

        } catch (Exception e) {
            log.error("Error parsing OSM element: {}", e.getMessage(), e);
            return null;
        }
    }

    private String getTagValue(JsonNode tags, String key) {
        JsonNode node = tags.get(key);
        return node != null ? node.asText() : null;
    }

    private String buildAddress(JsonNode tags) {
        StringBuilder address = new StringBuilder();
        String street = getTagValue(tags, "addr:street");
        String housenumber = getTagValue(tags, "addr:housenumber");
        String city = getTagValue(tags, "addr:city");
        String postcode = getTagValue(tags, "addr:postcode");

        if (street != null) {
            address.append(street);
            if (housenumber != null) {
                address.append(" ").append(housenumber);
            }
        }
        if (city != null) {
            if (address.length() > 0) address.append(", ");
            address.append(city);
        }
        if (postcode != null) {
            if (address.length() > 0) address.append(" ");
            address.append(postcode);
        }

        return address.length() > 0 ? address.toString() : null;
    }

    private List<String> extractPlaceTags(JsonNode tags) {
        List<String> placeTags = new ArrayList<>();

        // Amenity tags
        String amenity = getTagValue(tags, "amenity");
        if (amenity != null) {
            placeTags.add(amenity);
            // Özel eşleştirmeler
            switch (amenity) {
                case "cafe" -> placeTags.add("quiet");
                case "restaurant" -> placeTags.add("dining");
                case "bar", "pub" -> placeTags.add("social");
                case "fast_food" -> placeTags.add("quick");
            }
        }

        // Leisure tags
        String leisure = getTagValue(tags, "leisure");
        if (leisure != null) {
            placeTags.add(leisure);
            if (leisure.equals("park")) {
                placeTags.add("outdoor");
                placeTags.add("quiet");
            }
        }

        // Shop tags
        String shop = getTagValue(tags, "shop");
        if (shop != null) {
            placeTags.add(shop);
            if (shop.equals("bookstore")) {
                placeTags.add("quiet");
            }
        }

        // Tourism tags
        String tourism = getTagValue(tags, "tourism");
        if (tourism != null) {
            placeTags.add(tourism);
        }

        return placeTags;
    }

    /**
     * Belirli bir şehir/bölge için toplu sync
     */
    public void syncPlacesForArea(Double centerLat, Double centerLon, Integer radiusMeters) {
        syncPlacesFromOSM(centerLat, centerLon, radiusMeters);
    }
}

