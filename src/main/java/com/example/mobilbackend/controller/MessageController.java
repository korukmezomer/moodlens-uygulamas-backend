package com.example.mobilbackend.controller;

import com.example.mobilbackend.entity.Message;
import com.example.mobilbackend.service.MessageService;
import com.example.mobilbackend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class MessageController {
    
    private final MessageService messageService;
    private final JwtUtil jwtUtil;
    
    @PostMapping("/send")
    public ResponseEntity<?> sendMessage(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.of("error", "Authorization header is missing"));
            }
            
            String token = authHeader.substring(7);
            Long senderId = jwtUtil.extractUserId(token);
            
            if (senderId == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
            }
            
            Long receiverId = Long.valueOf(request.get("receiverId").toString());
            String content = request.get("content").toString();
            
            Message message = messageService.sendMessage(senderId, receiverId, content);
            return ResponseEntity.ok(message);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/conversation/{otherUserId}")
    public ResponseEntity<Map<String, Object>> getConversation(
            @PathVariable Long otherUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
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
            
            Pageable pageable = PageRequest.of(page, size);
            Page<Message> messages = messageService.getConversation(userId, otherUserId, pageable);
            
            // Mesajları okundu olarak işaretle
            messageService.markConversationAsRead(userId, otherUserId);
            
            // Frontend formatına uygun hale getir
            List<Map<String, Object>> content = messages.getContent().stream()
                .map(msg -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", msg.getId());
                    map.put("senderId", msg.getSender().getId());
                    map.put("receiverId", msg.getReceiver().getId());
                    map.put("senderUsername", msg.getSender().getUsername());
                    map.put("senderProfilePictureUrl", msg.getSender().getProfilePictureUrl() != null ? msg.getSender().getProfilePictureUrl() : "");
                    map.put("content", msg.getContent());
                    map.put("createdAt", msg.getCreatedAt().toString());
                    map.put("isRead", msg.getIsRead());
                    // Story bilgisini ekle
                    if (msg.getStory() != null) {
                        Map<String, Object> storyMap = new java.util.HashMap<>();
                        storyMap.put("id", msg.getStory().getId());
                        storyMap.put("imageUrl", msg.getStory().getImageUrl() != null ? msg.getStory().getImageUrl() : "");
                        storyMap.put("caption", msg.getStory().getCaption() != null ? msg.getStory().getCaption() : "");
                        storyMap.put("createdAt", msg.getStory().getCreatedAt().toString());
                        map.put("story", storyMap);
                    }
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            
            // Other user bilgisini ekle
            com.example.mobilbackend.entity.User otherUser = messageService.getOtherUser(userId, otherUserId);
            Map<String, Object> otherUserMap = new java.util.HashMap<>();
            otherUserMap.put("id", otherUser.getId());
            otherUserMap.put("username", otherUser.getUsername());
            otherUserMap.put("email", otherUser.getEmail() != null ? otherUser.getEmail() : "");
            otherUserMap.put("profilePictureUrl", otherUser.getProfilePictureUrl() != null ? otherUser.getProfilePictureUrl() : "");
            
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("content", content);
            response.put("otherUser", otherUserMap);
            response.put("totalElements", messages.getTotalElements());
            response.put("totalPages", messages.getTotalPages());
            response.put("currentPage", messages.getNumber());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/conversations")
    public ResponseEntity<List<Map<String, Object>>> getConversations(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Long userId = null;
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).build();
            }
            
            String token = authHeader.substring(7);
            userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).build();
            }
            
            List<com.example.mobilbackend.entity.User> conversations = messageService.getConversations(userId);
            List<Map<String, Object>> response = conversations.stream()
                .map(user -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", user.getId());
                    map.put("username", user.getUsername());
                    map.put("email", user.getEmail() != null ? user.getEmail() : "");
                    map.put("profilePictureUrl", user.getProfilePictureUrl() != null ? user.getProfilePictureUrl() : "");
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting conversations for user {}: {}", userId != null ? userId : "unknown", e.getMessage(), e);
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
            
            Long count = messageService.getUnreadCount(userId);
            return ResponseEntity.ok(Map.of("count", count));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @DeleteMapping("/{messageId}")
    public ResponseEntity<?> deleteMessage(
            @PathVariable Long messageId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.of("error", "Authorization header is missing"));
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
            }
            
            messageService.deleteMessage(messageId, userId);
            return ResponseEntity.ok(Map.of("message", "Mesaj silindi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @DeleteMapping("/bulk")
    public ResponseEntity<?> deleteMessages(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.of("error", "Authorization header is missing"));
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
            }
            
            @SuppressWarnings("unchecked")
            List<Long> messageIds = ((List<?>) request.get("messageIds"))
                .stream()
                .map(id -> Long.valueOf(id.toString()))
                .collect(java.util.stream.Collectors.toList());
            
            messageService.deleteMessages(messageIds, userId);
            return ResponseEntity.ok(Map.of("message", "Mesajlar silindi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @DeleteMapping("/conversations/{otherUserId}")
    public ResponseEntity<?> deleteConversation(
            @PathVariable Long otherUserId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.of("error", "Authorization header is missing"));
            }
            
            String token = authHeader.substring(7);
            Long userId = jwtUtil.extractUserId(token);
            
            if (userId == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
            }
            
            messageService.deleteConversation(userId, otherUserId);
            return ResponseEntity.ok(Map.of("message", "Konuşma silindi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Error deleting conversation with user {}: {}", otherUserId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Konuşma silinirken bir hata oluştu"));
        }
    }
}

