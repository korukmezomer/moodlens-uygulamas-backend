package com.example.mobilbackend.controller;

import com.example.mobilbackend.dto.EmotionLogRequest;
import com.example.mobilbackend.dto.EmotionLogResponse;
import com.example.mobilbackend.service.EmotionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/emotions")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmotionController {

    private final EmotionService emotionService;

    @PostMapping("/logs")
    public ResponseEntity<EmotionLogResponse> createEmotionLog(
            @Valid @RequestBody EmotionLogRequest request,
            Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new RuntimeException("Authentication required");
        }
        Long userId = getUserIdFromAuth(authentication);
        EmotionLogResponse response = emotionService.createEmotionLog(userId, request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/logs")
    public ResponseEntity<List<EmotionLogResponse>> getUserEmotionLogs(Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        List<EmotionLogResponse> logs = emotionService.getUserEmotionLogs(userId);
        return ResponseEntity.ok(logs);
    }

    private Long getUserIdFromAuth(Authentication authentication) {
        return (Long) authentication.getPrincipal();
    }
}

