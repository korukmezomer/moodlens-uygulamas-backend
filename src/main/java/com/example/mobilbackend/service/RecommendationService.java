package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.PlaceRecommendationResponse;
import com.example.mobilbackend.entity.*;
import com.example.mobilbackend.repository.EmotionPlaceMapRepository;
import com.example.mobilbackend.repository.PlaceRepository;
import com.example.mobilbackend.repository.PlaceVisitRepository;
import com.example.mobilbackend.repository.RecommendationRepository;
import com.example.mobilbackend.repository.UserPreferencesRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationService {

    private final PlaceRepository placeRepository;
    private final EmotionPlaceMapRepository emotionPlaceMapRepository;
    private final RecommendationRepository recommendationRepository;
    private final UserPreferencesRepository userPreferencesRepository;
    private final GooglePlacesService googlePlacesService;
    private final PlaceVisitRepository placeVisitRepository;

    @Value("${app.recommendation.max-results:20}")
    private int maxResults;

    @Value("${app.recommendation.default-radius:5000}")
    private int defaultRadius;
    
    // Minimum skor eşiği - daha kaliteli öneriler için
    private static final float MIN_SCORE_THRESHOLD = 2.0f;

    /**
     * Emotion log'a göre öneriler oluşturur
     */
    @Transactional
    public List<PlaceRecommendationResponse> generateRecommendations(EmotionLog emotionLog) {
        log.info("Generating recommendations for emotion: {}, user: {}", 
                emotionLog.getDetectedEmotion().getKey(), emotionLog.getUser().getId());

        // Kullanıcı tercihlerini al
        UserPreferences userPrefs = userPreferencesRepository.findByUserId(emotionLog.getUser().getId())
                .orElseGet(() -> {
                    // Default preferences oluştur (sadece okuma için)
                    UserPreferences defaultPrefs = new UserPreferences();
                    defaultPrefs.setPreferQuiet(true);
                    defaultPrefs.setMaxDistanceMeters(defaultRadius);
                    return defaultPrefs;
                });

        // Emotion'a göre place tag'lerini bul
        List<EmotionPlaceMap> emotionMappings = emotionPlaceMapRepository
                .findByEmotionId(emotionLog.getDetectedEmotion().getId());

        // Tag listesini çıkar
        List<String> relevantTags = new ArrayList<>();
        if (!emotionMappings.isEmpty()) {
            relevantTags = emotionMappings.stream()
                    .map(epm -> epm.getPlaceTag().getTag())
                    .distinct()
                    .collect(Collectors.toList());
        }

        // Yakındaki mekanları bul - Google Places API + Veritabanı
        List<Place> nearbyPlaces = new ArrayList<>();
        
        String emotionKey = emotionLog.getDetectedEmotion().getKey().toLowerCase();
        
        // 1. Google Places API'den mekan çek (ZORUNLU - VERİ TABANINA KAYDETME!)
        log.info("🔍 Checking Google Places API configuration...");
        boolean isConfigured = googlePlacesService.isConfigured();
        log.info("🔍 Google Places API configured: {}", isConfigured);
        
        if (!isConfigured) {
            log.error("==========================================");
            log.error("==== ❌ GOOGLE PLACES API NOT CONFIGURED ====");
            log.error("❌ CRITICAL: Google Places API key is missing or invalid!");
            log.error("❌ Please set google.places.api.key in application.properties");
            log.error("❌ System will use database only (VERY LIMITED RESULTS - EXPECT ONLY 2-4 PLACES)");
            log.error("==========================================");
            
            // API yoksa veritabanından al (sınırlı sonuç)
            if (!relevantTags.isEmpty()) {
                String[] tagsArray = relevantTags.toArray(new String[0]);
                nearbyPlaces.addAll(placeRepository.findNearbyPlacesByTags(
                        emotionLog.getLatitude(),
                        emotionLog.getLongitude(),
                        userPrefs.getMaxDistanceMeters() * 3, // 3x radius
                        tagsArray,
                        maxResults * 10 // Çok daha fazla mekan
                ));
            } else {
                nearbyPlaces.addAll(placeRepository.findNearbyPlaces(
                        emotionLog.getLatitude(),
                        emotionLog.getLongitude(),
                        userPrefs.getMaxDistanceMeters() * 3,
                        maxResults * 10
                ));
            }
            log.warn("⚠️ Fetched {} places from database (LIMITED - Google Places API required for more)", nearbyPlaces.size());
        } else {
            log.info("==========================================");
            log.info("==== ✅ FETCHING PLACES FROM GOOGLE PLACES API ====");
            log.info("Emotion: {}, Location: {},{}, Radius: {}m", 
                    emotionKey, emotionLog.getLatitude(), emotionLog.getLongitude(), 
                    userPrefs.getMaxDistanceMeters());
            log.info("==========================================");
            
            try {
                List<Place> googlePlaces = googlePlacesService.getNearbyPlacesByEmotion(
                        emotionKey,
                        emotionLog.getLatitude(),
                        emotionLog.getLongitude(),
                        userPrefs.getMaxDistanceMeters()
                );
                
                log.info("==== GOOGLE PLACES API RESULT: {} places ====", googlePlaces.size());
                
                // Google Places'tan gelen mekanları DOĞRUDAN kullan
                if (!googlePlaces.isEmpty()) {
                    nearbyPlaces.addAll(googlePlaces);
                    log.info("✅ Successfully fetched {} places from Google Places API", googlePlaces.size());
                    log.info("✅ These places are FRESH from Google - NOT from database");
                } else {
                    log.error("❌ Google Places API returned 0 places!");
                    log.error("❌ Possible reasons:");
                    log.error("   1. API key is invalid or not authorized");
                    log.error("   2. No places found in the specified radius");
                    log.error("   3. API quota exceeded");
                    log.error("   4. Billing not enabled");
                    log.error("Falling back to database (LIMITED RESULTS)...");
                    
                    // Fallback: Veritabanından çek
                    nearbyPlaces.addAll(placeRepository.findNearbyPlaces(
                            emotionLog.getLatitude(),
                            emotionLog.getLongitude(),
                            userPrefs.getMaxDistanceMeters() * 3,
                            maxResults * 10
                    ));
                }
            } catch (Exception e) {
                log.error("❌ CRITICAL ERROR fetching from Google Places API: {}", e.getMessage());
                log.error("Stack trace: ", e);
                log.error("Falling back to database (LIMITED RESULTS)...");
                
                // Hata durumunda veritabanından çek
                nearbyPlaces.addAll(placeRepository.findNearbyPlaces(
                        emotionLog.getLatitude(),
                        emotionLog.getLongitude(),
                        userPrefs.getMaxDistanceMeters() * 3,
                        maxResults * 10
                ));
            }
        }
        
        log.info("==== TOTAL NEARBY PLACES: {} ====", nearbyPlaces.size());


        // Kullanıcının ziyaret ettiği mekanları bul (son 7 gün - bunları BONUS ver)
        List<String> visitedIds = new ArrayList<>();
        try {
            visitedIds = placeVisitRepository
                    .findRecentVisitedPlaceIdsByUserId(emotionLog.getUser().getId(), 7);
        } catch (Exception e) {
            log.warn("Could not fetch visited places (table might not exist yet): {}", e.getMessage());
        }
        final List<String> recentVisitedExternalIds = visitedIds;
        
        // Kullanıcının daha önce gördüğü mekanları bul - SADECE AYIN GÜN
        Set<Long> shownIds = new HashSet<>();
        try {
            shownIds = recommendationRepository
                    .findRecentPlaceIdsByUserId(emotionLog.getUser().getId(), 0) // Sadece bugün
                    .stream()
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            log.warn("Could not fetch recently shown places: {}", e.getMessage());
        }
        final Set<Long> recentlyShownPlaceIds = shownIds;
        
        log.info("==== USER HISTORY ====");
        log.info("Recently shown (today): {} places", recentlyShownPlaceIds.size());
        log.info("Recently visited (last 7 days): {} places", recentVisitedExternalIds.size());

        // İsimsiz ve geçersiz mekanları filtrele - İYİLEŞTİRİLMİŞ FİLTRELEME
        int beforeFilter = nearbyPlaces.size();
        nearbyPlaces = nearbyPlaces.stream()
                .filter(place -> {
                    if (place == null) return false;
                    
                    String name = place.getName();
                    if (name == null || name.trim().isEmpty()) {
                        log.debug("Filtering place {}: null or empty name", place.getId());
                        return false;
                    }
                    
                    String nameLower = name.toLowerCase().trim();
                    
                    // İsimsiz mekan varyasyonlarını filtrele
                    if (nameLower.equals("isimsiz mekan") || 
                        nameLower.equals("unnamed place") ||
                        nameLower.equals("unnamed") ||
                        nameLower.equals("isimsiz") ||
                        nameLower.equals("bilinmeyen mekan") ||
                        nameLower.equals("unknown place") ||
                        nameLower.length() < 3) { // Çok kısa isimler (3 karakterden az)
                        log.debug("Filtering place {}: invalid name '{}'", place.getId(), name);
                        return false;
                    }
                    
                    // Çok genel isimleri filtrele
                    if (nameLower.matches("^(park|mekan|place|yer|location|restaurant|cafe|bar|shop|store)$")) {
                        log.debug("Filtering place {}: too generic name '{}'", place.getId(), name);
                        return false;
                    }
                    
                    // Koordinat kontrolü - geçersiz koordinatları filtrele
                    if (place.getLatitude() == null || place.getLongitude() == null) {
                        log.debug("Filtering place {}: null coordinates", place.getId());
                        return false;
                    }
                    
                    // Aşırı düşük rating'li mekanları filtrele (opsiyonel - çok agresif değil)
                    // Sadece çok düşük rating'leri filtrele (2.0 altı)
                    if (place.getRating() != null && place.getRating() < 2.0f) {
                        log.debug("Filtering place {}: very low rating ({})", place.getId(), place.getRating());
                        return false;
                    }
                    
                    return true;
                })
                .collect(Collectors.toList());
        
        log.info("Filtered out {} invalid places (before: {}, after: {})", 
                beforeFilter - nearbyPlaces.size(), beforeFilter, nearbyPlaces.size());
        
        if (nearbyPlaces.isEmpty()) {
            log.error("❌ NO VALID PLACES FOUND AFTER FILTERING!");
            log.error("This means Google Places API is not working or database has no valid places.");
        }
        
        // Skorlama - Ziyaret edilen mekanları bonus ver
        log.info("==== SCORING {} PLACES ====", nearbyPlaces.size());
        
        List<ScoredPlace> scoredPlaces = nearbyPlaces.stream()
                .map(place -> scorePlace(place, emotionLog, emotionMappings, userPrefs, 
                        recentlyShownPlaceIds, recentVisitedExternalIds))
                .filter(sp -> {
                    // Minimum skor eşiği kontrolü - daha kaliteli öneriler
                    if (sp.score < MIN_SCORE_THRESHOLD) {
                        log.debug("Filtering place {} with low score {} (< {})", 
                                sp.place.getName(), sp.score, MIN_SCORE_THRESHOLD);
                        return false;
                    }
                    return true;
                })
                .sorted(Comparator.comparing(ScoredPlace::getScore).reversed())
                .collect(Collectors.toList());
        
        log.info("Scored places after filtering (score >= {}): {}", MIN_SCORE_THRESHOLD, scoredPlaces.size());
        
        // Eğer çok az sonuç varsa, minimum eşiği düşür
        if (scoredPlaces.size() < maxResults / 2) {
            log.warn("⚠️ Only {} places above threshold {}, lowering threshold to get more results", 
                    scoredPlaces.size(), MIN_SCORE_THRESHOLD);
            // Tüm skorlanmış mekanları tekrar al (minimum eşik olmadan)
            scoredPlaces = nearbyPlaces.stream()
                    .map(place -> scorePlace(place, emotionLog, emotionMappings, userPrefs, 
                            recentlyShownPlaceIds, recentVisitedExternalIds))
                    .filter(sp -> sp.score > 0) // Sadece pozitif skor
                    .sorted(Comparator.comparing(ScoredPlace::getScore).reversed())
                    .collect(Collectors.toList());
            log.info("Re-scored places without strict threshold: {}", scoredPlaces.size());
        }
        
        // Log top 10 scores
        scoredPlaces.stream().limit(10).forEach(sp -> 
            log.info("  - {} ({}): score={}", sp.place.getName(), sp.place.getTags(), sp.score)
        );
        
        // Çeşitlilik algoritması: Kategorilere göre dağıt
        List<ScoredPlace> diversifiedPlaces = diversifyRecommendations(scoredPlaces, maxResults);
        
        log.info("==== FINAL {} DIVERSIFIED PLACES ====", diversifiedPlaces.size());

        // Eğer hala öneri yoksa, en azından birkaç genel mekan öner
        if (diversifiedPlaces.isEmpty() && !nearbyPlaces.isEmpty()) {
            log.warn("No scored places found after filtering, using all nearby places with basic scoring");
            List<ScoredPlace> basicScored = nearbyPlaces.stream()
                    .limit(maxResults)
                    .map(place -> {
                        double distance = calculateDistance(
                                emotionLog.getLatitude(), emotionLog.getLongitude(),
                                place.getLatitude(), place.getLongitude()
                        );
                        // Ziyaret edilmişse bonus ver
                        float baseScore = 1.0f;
                        if (place.getExternalId() != null && recentVisitedExternalIds.contains(place.getExternalId())) {
                            baseScore = 2.5f;
                        }
                        return new ScoredPlace(place, baseScore, distance);
                    })
                    .sorted(Comparator.comparing(ScoredPlace::getScore).reversed())
                    .collect(Collectors.toList());
            diversifiedPlaces = basicScored;
        }
        
        log.info("Final {} recommendations will be returned", diversifiedPlaces.size());

        // Response oluştur - Recommendations tablosuna KAYDETME (gereksiz)
        // Sadece response döndür, veri tabanına kaydetme
        List<PlaceRecommendationResponse> recommendations = new ArrayList<>();
        for (ScoredPlace scoredPlace : diversifiedPlaces) {
            // Ziyaret edilmişse özel işaret ekle
            boolean wasVisited = scoredPlace.place.getExternalId() != null && 
                    recentVisitedExternalIds.contains(scoredPlace.place.getExternalId());
            
            PlaceRecommendationResponse response = mapToResponse(
                    scoredPlace.place, 
                    scoredPlace.score, 
                    emotionLog.getLatitude(), 
                    emotionLog.getLongitude()
            );
            
            // Ziyaret edilmişse description'a ekle
            if (wasVisited) {
                String desc = response.getDescription() != null ? response.getDescription() : "";
                response.setDescription("🔁 Daha önce buraya gittin! • " + desc);
            }
            
            recommendations.add(response);
        }

        log.info("Generated {} recommendations for user {} (NOT saved to database)", 
                recommendations.size(), emotionLog.getUser().getId());
        return recommendations;
    }

    /**
     * Place için skor hesaplar - İYİLEŞTİRİLMİŞ VERSİYON
     */
    private ScoredPlace scorePlace(Place place, EmotionLog emotionLog, 
                                   List<EmotionPlaceMap> emotionMappings, 
                                   UserPreferences userPrefs,
                                   Set<Long> recentlyShownPlaceIds,
                                   List<String> recentVisitedExternalIds) {
        float score = 0.0f;
        String emotionKey = emotionLog.getDetectedEmotion().getKey().toLowerCase();

        // 1. Emotion-weight faktörü - İYİLEŞTİRİLMİŞ
        float emotionWeight = 1.0f;
        float maxEmotionWeight = 1.0f;
        
        // A) Veritabanındaki emotion-place mapping'leri kontrol et
        if (place.getTags() != null) {
            for (EmotionPlaceMap mapping : emotionMappings) {
                String tag = mapping.getPlaceTag().getTag();
                // Tag direkt eşleşmesi
                if (place.getTags().contains(tag)) {
                    maxEmotionWeight = Math.max(maxEmotionWeight, mapping.getWeight());
                }
                // Tag'in içeriğinde arama (örneğin "cafe" tag'i "Kafe" içeriyorsa)
                for (String placeTag : place.getTags()) {
                    if (placeTag.toLowerCase().contains(tag.toLowerCase()) || 
                        tag.toLowerCase().contains(placeTag.toLowerCase())) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, mapping.getWeight());
                    }
                }
            }
        }
        
        // B) Google Places API place types'a göre emotion matching (ÇOK ÖNEMLİ!)
        // Google Places Service'deki EMOTION_TO_PLACE_TYPES mapping'ini kullan
        List<String> emotionPlaceTypes = googlePlacesService.getEmotionPlaceTypes(emotionKey);
        if (place.getTags() != null && !emotionPlaceTypes.isEmpty()) {
            // Place'in tags'lerinde emotion'a uygun type var mı?
            for (String placeTag : place.getTags()) {
                String lowerTag = placeTag.toLowerCase();
                // Türkçe karşılıkları da kontrol et
                if (lowerTag.contains("restoran") || lowerTag.contains("restaurant")) {
                    if (emotionPlaceTypes.contains("restaurant")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 2.0f); // Yüksek bonus
                    }
                }
                if (lowerTag.contains("kafe") || lowerTag.contains("cafe")) {
                    if (emotionPlaceTypes.contains("cafe")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 2.0f);
                    }
                }
                if (lowerTag.contains("park")) {
                    if (emotionPlaceTypes.contains("park")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 2.0f);
                    }
                }
                if (lowerTag.contains("bar")) {
                    if (emotionPlaceTypes.contains("bar")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("müze") || lowerTag.contains("museum")) {
                    if (emotionPlaceTypes.contains("museum")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("spa")) {
                    if (emotionPlaceTypes.contains("spa")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 2.2f);
                    }
                }
                if (lowerTag.contains("spor") || lowerTag.contains("gym")) {
                    if (emotionPlaceTypes.contains("gym")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 2.0f);
                    }
                }
                if (lowerTag.contains("sinema") || lowerTag.contains("movie") || lowerTag.contains("cinema")) {
                    if (emotionPlaceTypes.contains("movie_theater")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("kütüphane") || lowerTag.contains("library")) {
                    if (emotionPlaceTypes.contains("library")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("kitap") || lowerTag.contains("book")) {
                    if (emotionPlaceTypes.contains("book_store")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("galeri") || lowerTag.contains("gallery")) {
                    if (emotionPlaceTypes.contains("art_gallery")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("eğlence") || lowerTag.contains("amusement")) {
                    if (emotionPlaceTypes.contains("amusement_park")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 2.0f);
                    }
                }
                if (lowerTag.contains("gece") || lowerTag.contains("night_club")) {
                    if (emotionPlaceTypes.contains("night_club")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("stadyum") || lowerTag.contains("stadium")) {
                    if (emotionPlaceTypes.contains("stadium")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("akvaryum") || lowerTag.contains("aquarium")) {
                    if (emotionPlaceTypes.contains("aquarium")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("hayvanat") || lowerTag.contains("zoo")) {
                    if (emotionPlaceTypes.contains("zoo")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.8f);
                    }
                }
                if (lowerTag.contains("avm") || lowerTag.contains("mall") || lowerTag.contains("shopping")) {
                    if (emotionPlaceTypes.contains("shopping_mall")) {
                        maxEmotionWeight = Math.max(maxEmotionWeight, 1.5f);
                    }
                }
            }
        }
        
        emotionWeight = maxEmotionWeight;
        score += emotionWeight * 3.0f; // Base score artırıldı (2.0 -> 3.0)

        // 2. Mesafe faktörü (daha yakın = daha yüksek skor) - İYİLEŞTİRİLMİŞ
        double distance = calculateDistance(
                emotionLog.getLatitude(), emotionLog.getLongitude(),
                place.getLatitude(), place.getLongitude()
        );
        double distanceKm = distance / 1000.0;
        
        // Mesafe faktörünü daha agresif yap - 2km içinde çok yüksek, 5km'ye kadar iyi, sonra azalır
        float distanceFactor;
        if (distanceKm <= 2.0) {
            distanceFactor = 1.5f; // Çok yakın - maksimum bonus
        } else if (distanceKm <= 5.0) {
            distanceFactor = 1.0f + (float)(2.0 / distanceKm); // İyi mesafe
        } else if (distanceKm <= 10.0) {
            distanceFactor = 0.8f + (float)(1.0 / distanceKm); // Orta mesafe
        } else {
            distanceFactor = (float)(1.0 / (0.3 + distanceKm)); // Uzak - az bonus
        }
        score *= (1.0f + distanceFactor * 2.0f);

        // 3. Rating faktörü - ÇOK DAHA ÖNEMLİ HALE GETİRİLDİ
        if (place.getRating() != null) {
            // 4.5+ rating = maksimum bonus, 4.0+ = çok iyi, 3.5+ = iyi, 3.0+ = orta, altı = düşük
            float rating = place.getRating();
            float ratingFactor;
            if (rating >= 4.5f) {
                ratingFactor = 2.0f; // Mükemmel mekan - maksimum bonus
            } else if (rating >= 4.0f) {
                ratingFactor = 1.7f; // Çok iyi mekan
            } else if (rating >= 3.5f) {
                ratingFactor = 1.4f; // İyi mekan
            } else if (rating >= 3.0f) {
                ratingFactor = 1.1f; // Orta mekan
            } else {
                ratingFactor = 0.9f; // Düşük rating - hafif ceza
            }
            score *= ratingFactor;
            
            // Kullanıcı yorum sayısı da önemli - 100+ yorum = ekstra güvenilirlik
            // (userRatingsTotal şu an Place entity'de yok ama gelecekte eklenebilir)
        } else {
            // Rating yoksa daha fazla ceza (önceden 0.9, şimdi 0.7)
            score *= 0.7f;
        }

        // 4. Kullanıcı tercih faktörü
        float preferenceFactor = 1.0f;
        if (userPrefs.getPreferQuiet() != null && userPrefs.getPreferQuiet()) {
            if (place.getTags() != null && place.getTags().contains("quiet")) {
                preferenceFactor = 1.3f;
            }
        }
        if (userPrefs.getPreferredTags() != null && !userPrefs.getPreferredTags().isEmpty()) {
            for (String preferredTag : userPrefs.getPreferredTags()) {
                if (place.getTags() != null && place.getTags().contains(preferredTag)) {
                    preferenceFactor = Math.max(preferenceFactor, 1.2f);
                }
            }
        }
        score *= preferenceFactor;

        // 5. Confidence faktörü (emotion detection güvenilirliği)
        score *= (0.7f + emotionLog.getConfidence() * 0.3f);
        
        // 6. Ziyaret geçmişi faktörü - BÜYÜK BONUS
        if (place.getExternalId() != null && recentVisitedExternalIds.contains(place.getExternalId())) {
            score *= 2.5f; // Daha önce gittiyse %150 BONUS - "Geçen hafta gittin, yine git!" önerisi
            log.debug("Place {} visited before, giving huge bonus", place.getName());
        }
        
        // 7. Yenilik faktörü - Son 1 günde görüldüyse hafif ceza
        if (place.getId() != null && recentlyShownPlaceIds.contains(place.getId())) {
            score *= 0.9f; // Görüldüyse sadece %10 ceza (çok fazla filtrelemeyelim)
        }
        
        // 8. Rastgelelik faktörü - Daha az agresif (daha iyi öneriler için)
        // Rastgelelik faktörünü azaltıyoruz - kaliteli mekanlar öne çıksın
        long seed = (place.getExternalId() != null ? place.getExternalId().hashCode() : 0) 
                    + System.currentTimeMillis() / 5000; // 5 saniyede bir değişir (daha az değişken)
        Random random = new Random(seed);
        float randomnessFactor = 0.85f + (random.nextFloat() * 0.3f); // 0.85 - 1.15 arası (daha az rastgelelik)
        score *= randomnessFactor;
        
        // 9. Ekstra kalite faktörleri
        // A) İsim uzunluğu ve anlamlılığı - daha iyi isimli mekanlar
        String placeName = place.getName();
        if (placeName != null && placeName.length() >= 5 && placeName.length() <= 50) {
            score *= 1.05f; // İyi isimli mekanlar hafif bonus
        }
        
        // B) Adres bilgisi - adresi olan mekanlar daha güvenilir
        if (place.getAddress() != null && !place.getAddress().trim().isEmpty()) {
            score *= 1.03f; // Adresli mekanlar hafif bonus
        }
        
        // C) Tag sayısı - daha fazla tag = daha iyi kategorize edilmiş
        if (place.getTags() != null && place.getTags().size() >= 3) {
            score *= 1.02f; // İyi kategorize edilmiş mekanlar hafif bonus
        }
        
        // Final skor - negatif olmaması için kontrol
        if (score < 0.1f) {
            score = 0.1f; // Minimum skor
        }

        return new ScoredPlace(place, score, distance);
    }
    
    /**
     * Önerileri kategorilere göre çeşitlendirir - İYİLEŞTİRİLMİŞ VERSİYON
     */
    private List<ScoredPlace> diversifyRecommendations(List<ScoredPlace> scoredPlaces, int maxResults) {
        if (scoredPlaces.isEmpty()) {
            return new ArrayList<>();
        }
        
        // Kategorilere göre grupla
        Map<String, List<ScoredPlace>> placesByCategory = new HashMap<>();
        for (ScoredPlace sp : scoredPlaces) {
            String category = determineCategory(sp.place.getTags());
            placesByCategory.computeIfAbsent(category, k -> new ArrayList<>()).add(sp);
        }
        
        log.info("Places grouped into {} categories: {}", placesByCategory.size(), placesByCategory.keySet());
        
        // Her kategoriden en az 1-2 mekan al (ama çok fazla değil - skor kalitesi önemli)
        List<ScoredPlace> diversified = new ArrayList<>();
        int numCategories = placesByCategory.size();
        
        if (numCategories <= 5) {
            // 5 veya daha az kategori varsa, her kategoriden dengeli al
            int placesPerCategory = Math.max(1, (maxResults + numCategories - 1) / numCategories); // Yuvarlama ile
            
            for (Map.Entry<String, List<ScoredPlace>> entry : placesByCategory.entrySet()) {
                List<ScoredPlace> categoryPlaces = entry.getValue();
                // Her kategoriden en yüksek skorlu mekanları al
                int toTake = Math.min(placesPerCategory, categoryPlaces.size());
                diversified.addAll(categoryPlaces.stream()
                        .sorted(Comparator.comparing(ScoredPlace::getScore).reversed())
                        .limit(toTake)
                        .collect(Collectors.toList()));
            }
        } else {
            // 5'ten fazla kategori varsa, en çeşitli kategorilerden al
            // Her kategoriden maksimum 1-2 mekan
            int placesPerCategory = Math.max(1, maxResults / numCategories);
            for (Map.Entry<String, List<ScoredPlace>> entry : placesByCategory.entrySet()) {
                List<ScoredPlace> categoryPlaces = entry.getValue();
                int toTake = Math.min(placesPerCategory, categoryPlaces.size());
                if (toTake > 0) {
                    diversified.addAll(categoryPlaces.stream()
                            .sorted(Comparator.comparing(ScoredPlace::getScore).reversed())
                            .limit(toTake)
                            .collect(Collectors.toList()));
                }
            }
        }
        
        // Kalan yerleri en yüksek skorlu mekanlarla doldur (skor kalitesi öncelikli!)
        Set<Long> alreadyAdded = diversified.stream()
                .map(sp -> sp.place.getId() != null ? sp.place.getId() : 0L)
                .collect(Collectors.toSet());
        
        List<ScoredPlace> remaining = scoredPlaces.stream()
                .filter(sp -> {
                    Long placeId = sp.place.getId() != null ? sp.place.getId() : 0L;
                    return !alreadyAdded.contains(placeId);
                })
                .sorted(Comparator.comparing(ScoredPlace::getScore).reversed())
                .limit(Math.max(0, maxResults - diversified.size()))
                .collect(Collectors.toList());
        
        diversified.addAll(remaining);
        
        // Skor sırasına göre tekrar sırala (en yüksek skorlu önce)
        diversified.sort((a, b) -> Float.compare(b.score, a.score));
        
        // İlk maxResults kadarını al (eğer fazla varsa)
        if (diversified.size() > maxResults) {
            diversified = diversified.subList(0, maxResults);
        }
        
        log.info("Diversified recommendations: {} places from {} categories", diversified.size(), placesByCategory.size());
        
        return diversified;
    }

    /**
     * Haversine formülü ile mesafe hesaplama (metre cinsinden)
     */
    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371000; // Dünya yarıçapı (metre)

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    /**
     * Place'i response DTO'ya dönüştürür
     */
    private PlaceRecommendationResponse mapToResponse(Place place, Float score, 
                                                      Double userLat, Double userLon) {
        // İsim kontrolü - geçersiz isimleri filtrele (ÇOK AGRESİF)
        String placeName = place.getName();
        if (placeName == null || placeName.trim().isEmpty()) {
            log.error("❌ Place {} has null or empty name - THIS SHOULD NOT HAPPEN!", place.getId());
            placeName = "Geçersiz Mekan"; // Fallback
        } else {
            String nameLower = placeName.toLowerCase().trim();
            if (nameLower.equals("isimsiz mekan") || 
                nameLower.equals("unnamed place") ||
                nameLower.equals("unnamed") ||
                nameLower.equals("isimsiz") ||
                nameLower.equals("bilinmeyen mekan") ||
                nameLower.equals("unknown place") ||
                nameLower.length() < 3) {
                log.error("❌ Place {} has invalid name '{}' - THIS SHOULD NOT HAPPEN!", place.getId(), placeName);
                placeName = determineCategory(place.getTags()) + " (İsimsiz)";
            }
        }
        
        double distanceMeters = calculateDistance(userLat, userLon, place.getLatitude(), place.getLongitude());
        double distanceKm = distanceMeters / 1000.0;

        // Kategori belirleme
        String category = determineCategory(place.getTags());

        return PlaceRecommendationResponse.builder()
                .id(place.getId())
                .name(placeName)
                .description(place.getDescription())
                .address(place.getAddress())
                .latitude(place.getLatitude())
                .longitude(place.getLongitude())
                .tags(place.getTags())
                .rating(place.getRating())
                .score(score)
                .distanceMeters(distanceMeters)
                .distance(distanceKm) // KM cinsinden
                .category(category)
                .openHours(place.getOpenHours())
                .imageUrl(place.getImageUrl())
                .website(place.getWebsite())
                .phone(place.getPhone())
                .externalId(place.getExternalId()) // Google Places ID
                .build();
    }

    /**
     * Tag'lere göre kategori belirler
     */
    private String determineCategory(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return "Mekan";
        }

        for (String tag : tags) {
            String lowerTag = tag.toLowerCase();
            // Etkinlik kategorileri
            if (lowerTag.contains("event") || lowerTag.contains("etkinlik")) {
                return "Etkinlik";
            }
            // Yeme-içme kategorileri
            if (lowerTag.contains("cafe") || lowerTag.contains("kafe")) {
                return "Kafe";
            }
            if (lowerTag.contains("restaurant") || lowerTag.contains("restoran")) {
                return "Restoran";
            }
            if (lowerTag.contains("bar")) {
                return "Bar";
            }
            if (lowerTag.contains("bakery") || lowerTag.contains("fırın")) {
                return "Fırın";
            }
            // Park ve doğa
            if (lowerTag.contains("park")) {
                return "Park";
            }
            // Kültür-sanat kategorileri
            if (lowerTag.contains("museum") || lowerTag.contains("müze")) {
                return "Müze";
            }
            if (lowerTag.contains("cinema") || lowerTag.contains("sinema") || lowerTag.contains("movie")) {
                return "Sinema";
            }
            if (lowerTag.contains("theatre") || lowerTag.contains("tiyatro")) {
                return "Tiyatro";
            }
            if (lowerTag.contains("gallery") || lowerTag.contains("galeri")) {
                return "Galeri";
            }
            if (lowerTag.contains("library") || lowerTag.contains("kütüphane")) {
                return "Kütüphane";
            }
            // Eğlence kategorileri
            if (lowerTag.contains("amusement") || lowerTag.contains("eğlence")) {
                return "Eğlence Parkı";
            }
            if (lowerTag.contains("bowling")) {
                return "Bowling";
            }
            if (lowerTag.contains("night_club") || lowerTag.contains("gece")) {
                return "Gece Kulübü";
            }
            // Sağlık ve wellness
            if (lowerTag.contains("spa")) {
                return "Spa";
            }
            if (lowerTag.contains("gym") || lowerTag.contains("spor")) {
                return "Spor Salonu";
            }
            // Alışveriş
            if (lowerTag.contains("shopping") || lowerTag.contains("avm") || lowerTag.contains("mall")) {
                return "AVM";
            }
            if (lowerTag.contains("book") || lowerTag.contains("kitap")) {
                return "Kitapçı";
            }
            // Turistik yerler
            if (lowerTag.contains("tourist") || lowerTag.contains("turist")) {
                return "Turistik Yer";
            }
            if (lowerTag.contains("zoo") || lowerTag.contains("hayvanat")) {
                return "Hayvanat Bahçesi";
            }
            if (lowerTag.contains("aquarium") || lowerTag.contains("akvaryum")) {
                return "Akvaryum";
            }
        }

        return "Mekan";
    }

    /**
     * Skorlanmış place için iç sınıf
     */
    private static class ScoredPlace {
        Place place;
        float score;
        double distance;

        ScoredPlace(Place place, float score, double distance) {
            this.place = place;
            this.score = score;
            this.distance = distance;
        }

        float getScore() {
            return score;
        }
    }

    /**
     * Kullanıcıya önerileri getirir
     * NOT: Cache kaldırıldı - her seferinde fresh data döner
     */
    public List<PlaceRecommendationResponse> getRecommendations(Long userId, Long emotionLogId) {
        List<Recommendation> recommendations = recommendationRepository
                .findByUserIdAndEmotionLogId(userId, emotionLogId);

        return recommendations.stream()
                .filter(rec -> {
                    // İsimsiz mekanları filtrele
                    String name = rec.getPlace().getName();
                    if (name == null || name.trim().isEmpty()) {
                        return false;
                    }
                    String nameLower = name.toLowerCase().trim();
                    return !nameLower.equals("isimsiz mekan") && 
                           !nameLower.equals("unnamed place") &&
                           !nameLower.equals("unnamed");
                })
                .map(rec -> {
                    double distance = calculateDistance(
                            rec.getEmotionLog().getLatitude(),
                            rec.getEmotionLog().getLongitude(),
                            rec.getPlace().getLatitude(),
                            rec.getPlace().getLongitude()
                    );
                    return mapToResponse(rec.getPlace(), rec.getScore(),
                            rec.getEmotionLog().getLatitude(),
                            rec.getEmotionLog().getLongitude());
                })
                .collect(Collectors.toList());
    }

    /**
     * Kullanıcının son önerilerini getirir
     */
    public List<PlaceRecommendationResponse> getRecentRecommendations(Long userId, Integer limit) {
        org.springframework.data.domain.Pageable pageable = 
                org.springframework.data.domain.PageRequest.of(0, limit * 2); // Daha fazla çek, filtrele
        
        List<Recommendation> recommendations = recommendationRepository
                .findRecentByUserId(userId, pageable);

        return recommendations.stream()
                .filter(rec -> {
                    // İsimsiz mekanları filtrele
                    String name = rec.getPlace().getName();
                    if (name == null || name.trim().isEmpty()) {
                        return false;
                    }
                    String nameLower = name.toLowerCase().trim();
                    return !nameLower.equals("isimsiz mekan") && 
                           !nameLower.equals("unnamed place") &&
                           !nameLower.equals("unnamed");
                })
                .limit(limit)
                .map(rec -> {
                    double distance = calculateDistance(
                            rec.getEmotionLog().getLatitude(),
                            rec.getEmotionLog().getLongitude(),
                            rec.getPlace().getLatitude(),
                            rec.getPlace().getLongitude()
                    );
                    return mapToResponse(rec.getPlace(), rec.getScore(),
                            rec.getEmotionLog().getLatitude(),
                            rec.getEmotionLog().getLongitude());
                })
                .collect(Collectors.toList());
    }
}

