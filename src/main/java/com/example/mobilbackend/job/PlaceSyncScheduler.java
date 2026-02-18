package com.example.mobilbackend.job;

import com.example.mobilbackend.entity.EmotionLog;
import com.example.mobilbackend.repository.EmotionLogRepository;
import com.example.mobilbackend.service.PlaceSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class PlaceSyncScheduler {

    private final PlaceSyncService placeSyncService;
    private final EmotionLogRepository emotionLogRepository;

    @Value("${osm.sync.enabled:true}")
    private boolean syncEnabled;

    @Value("${osm.sync.cron:0 */30 * * * *}")
    private String syncCron;

    /**
     * Son 24 saatteki emotion log'ların konumları etrafında mekanları sync eder
     * Her 30 dakikada bir çalışır (application.properties'ten ayarlanabilir)
     */
    @Scheduled(cron = "${osm.sync.cron:0 */30 * * * *}")
    public void syncPlacesForRecentEmotionLogs() {
        if (!syncEnabled) {
            log.debug("OSM sync is disabled");
            return;
        }

        log.info("Starting scheduled OSM place sync");

        try {
            // Son 24 saatteki emotion log'ları al
            List<EmotionLog> recentLogs = emotionLogRepository.findAll().stream()
                    .filter(log -> log.getCreatedAt().isAfter(
                            java.time.LocalDateTime.now().minusHours(24)))
                    .limit(10) // En fazla 10 farklı konum için sync
                    .toList();

            if (recentLogs.isEmpty()) {
                log.info("No recent emotion logs found for sync");
                return;
            }

            int syncedCount = 0;
            for (EmotionLog emotionLog : recentLogs) {
                try {
                    placeSyncService.syncPlacesFromOSM(
                            emotionLog.getLatitude(),
                            emotionLog.getLongitude(),
                            5000 // 5km radius
                    );
                    syncedCount++;
                } catch (Exception e) {
                    log.error("Error syncing places for location: {}, {}", 
                            emotionLog.getLatitude(), emotionLog.getLongitude(), e);
                }
            }

            log.info("Scheduled OSM sync completed. Synced {} locations", syncedCount);

        } catch (Exception e) {
            log.error("Error in scheduled OSM sync job", e);
        }
    }

    /**
     * Belirli şehirler için periyodik sync (opsiyonel)
     * Örnek: İstanbul, Ankara, İzmir için
     */
    @Scheduled(cron = "0 0 2 * * *") // Her gün saat 02:00'de
    public void syncPlacesForMajorCities() {
        if (!syncEnabled) {
            return;
        }

        log.info("Starting major cities OSM sync");

        // Türkiye'deki büyük şehirler (örnek)
        double[][] majorCities = {
                {41.0082, 28.9784}, // İstanbul
                {39.9334, 32.8597}, // Ankara
                {38.4237, 27.1428}, // İzmir
                {36.8841, 30.7056}, // Antalya
                {37.0662, 37.3833}  // Gaziantep
        };

        for (double[] city : majorCities) {
            try {
                placeSyncService.syncPlacesFromOSM(city[0], city[1], 10000); // 10km radius
                log.info("Synced places for city at {}, {}", city[0], city[1]);
            } catch (Exception e) {
                log.error("Error syncing city at {}, {}", city[0], city[1], e);
            }
        }
    }
}

