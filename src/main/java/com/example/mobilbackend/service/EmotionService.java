package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.EmotionLogRequest;
import com.example.mobilbackend.dto.EmotionLogResponse;
import com.example.mobilbackend.dto.PlaceRecommendationResponse;
import com.example.mobilbackend.entity.*;
import com.example.mobilbackend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmotionService {

    private final EmotionLogRepository emotionLogRepository;
    private final EmotionRepository emotionRepository;
    private final UserRepository userRepository;
    private final PhotoRepository photoRepository;
    private final RecommendationService recommendationService;

    @Transactional
    public EmotionLogResponse createEmotionLog(Long userId, EmotionLogRequest request) {
        // User kontrolü
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Emotion kontrolü
        Emotion emotion = emotionRepository.findByKey(request.getEmotionKey())
                .orElseThrow(() -> new RuntimeException("Emotion not found: " + request.getEmotionKey()));

        // Photo kontrolü (opsiyonel)
        Photo photo = null;
        if (request.getPhotoId() != null) {
            photo = photoRepository.findById(request.getPhotoId())
                    .orElse(null);
        }

        // EmotionLog oluştur
        EmotionLog emotionLog = EmotionLog.builder()
                .user(user)
                .photo(photo)
                .detectedEmotion(emotion)
                .confidence(request.getConfidence())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .rawOutput(request.getRawOutput())
                .build();

        emotionLog = emotionLogRepository.save(emotionLog);

        // Önerileri oluştur
        List<PlaceRecommendationResponse> recommendations = recommendationService.generateRecommendations(emotionLog);

        // Response oluştur
        return EmotionLogResponse.builder()
                .id(emotionLog.getId())
                .emotionKey(emotion.getKey())
                .emotionDisplayName(emotion.getDisplayName())
                .confidence(emotionLog.getConfidence())
                .latitude(emotionLog.getLatitude())
                .longitude(emotionLog.getLongitude())
                .createdAt(emotionLog.getCreatedAt())
                .recommendations(recommendations)
                .build();
    }

    @Transactional(readOnly = true)
    public List<EmotionLogResponse> getUserEmotionLogs(Long userId) {
        List<EmotionLog> logs = emotionLogRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return logs.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private EmotionLogResponse mapToResponse(EmotionLog emotionLog) {
        return EmotionLogResponse.builder()
                .id(emotionLog.getId())
                .emotionKey(emotionLog.getDetectedEmotion().getKey())
                .emotionDisplayName(emotionLog.getDetectedEmotion().getDisplayName())
                .confidence(emotionLog.getConfidence())
                .latitude(emotionLog.getLatitude())
                .longitude(emotionLog.getLongitude())
                .createdAt(emotionLog.getCreatedAt())
                .recommendations(List.of()) // Lazy loading için boş
                .build();
    }
}

