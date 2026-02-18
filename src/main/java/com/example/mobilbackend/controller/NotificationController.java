package com.example.mobilbackend.controller;

import com.example.mobilbackend.entity.Notification;
import com.example.mobilbackend.service.NotificationService;
import com.example.mobilbackend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class NotificationController {
    
    private final NotificationService notificationService;
    private final JwtUtil jwtUtil;
    
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getNotifications(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).build();
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            
            List<Notification> notifications = notificationService.getUserNotifications(userId);
            List<Map<String, Object>> response = notifications.stream()
                .map(notif -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", notif.getId());
                    map.put("type", notif.getType());
                    map.put("title", notif.getTitle());
                    map.put("message", notif.getMessage());
                    map.put("isRead", notif.getIsRead());
                    map.put("createdAt", notif.getCreatedAt().toString());
                    if (notif.getRelatedUser() != null) {
                        Map<String, Object> relatedUser = new HashMap<>();
                        relatedUser.put("id", notif.getRelatedUser().getId());
                        relatedUser.put("username", notif.getRelatedUser().getUsername());
                        relatedUser.put("profilePictureUrl", notif.getRelatedUser().getProfilePictureUrl());
                        map.put("relatedUser", relatedUser);
                    }
                    map.put("relatedEntityId", notif.getRelatedEntityId());
                    return map;
                })
                .collect(Collectors.toList());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).build();
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            
            Long count = notificationService.getUnreadCount(userId);
            return ResponseEntity.ok(Map.of("count", count));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @PostMapping("/{notificationId}/read")
    public ResponseEntity<?> markAsRead(
            @PathVariable Long notificationId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).build();
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            
            notificationService.markAsRead(notificationId, userId);
            return ResponseEntity.ok(Map.of("message", "Bildirim okundu olarak işaretlendi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PostMapping("/read-all")
    public ResponseEntity<?> markAllAsRead(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).build();
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            
            notificationService.markAllAsRead(userId);
            return ResponseEntity.ok(Map.of("message", "Tüm bildirimler okundu olarak işaretlendi"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<?> deleteNotification(
            @PathVariable Long notificationId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).build();
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            
            notificationService.deleteNotification(notificationId, userId);
            return ResponseEntity.ok(Map.of("message", "Bildirim silindi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

