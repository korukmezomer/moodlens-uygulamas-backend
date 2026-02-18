package com.example.mobilbackend.controller;

import com.example.mobilbackend.entity.Message;
import com.example.mobilbackend.entity.Story;
import com.example.mobilbackend.entity.StoryView;
import com.example.mobilbackend.service.MessageService;
import com.example.mobilbackend.service.StoryService;
import com.example.mobilbackend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stories")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class StoryController {
    
    private final StoryService storyService;
    private final MessageService messageService;
    private final JwtUtil jwtUtil;
    
    @Value("${app.photo.upload-dir:uploads/photos}")
    private String uploadDir;
    
    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> createStory(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String caption,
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
            
            // Story için özel klasör
            Path storyUploadPath = Paths.get(uploadDir, "stories");
            if (!Files.exists(storyUploadPath)) {
                Files.createDirectories(storyUploadPath);
            }
            
            // Dosya uzantısı kontrolü
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || !isValidImageFile(originalFilename)) {
                return ResponseEntity.badRequest().body(Map.of("error", "Invalid file type. Only images are allowed."));
            }
            
            // Benzersiz dosya adı oluştur
            String fileExtension = getFileExtension(originalFilename);
            String uniqueFileName = "story_" + userId + "_" + UUID.randomUUID().toString() + fileExtension;
            Path filePath = storyUploadPath.resolve(uniqueFileName);
            
            // Dosyayı kaydet
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // URL oluştur
            String imageUrl = "/uploads/photos/stories/" + uniqueFileName;
            
            Story story = storyService.createStory(userId, imageUrl, caption);
            return ResponseEntity.ok(story);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to upload story: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    private boolean isValidImageFile(String filename) {
        String extension = getFileExtension(filename).toLowerCase();
        return extension.equals(".jpg") || extension.equals(".jpeg") || 
               extension.equals(".png") || extension.equals(".webp");
    }
    
    private String getFileExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        return lastDot > 0 ? filename.substring(lastDot) : "";
    }
    
    @GetMapping("/my")
    public ResponseEntity<List<Map<String, Object>>> getMyStories(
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
            
            List<Story> stories = storyService.getUserStories(userId);
            List<Map<String, Object>> response = stories.stream()
                .map(story -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", story.getId());
                    if (story.getUser() != null) {
                        map.put("userId", story.getUser().getId());
                        String username = story.getUser().getUsername() != null ? story.getUser().getUsername() : "";
                        String profilePictureUrl = story.getUser().getProfilePictureUrl() != null ? story.getUser().getProfilePictureUrl() : "";
                        
                        // Direkt username ve profilePictureUrl
                        map.put("username", username);
                        map.put("profilePictureUrl", profilePictureUrl);
                        
                        // User objesi (frontend uyumluluğu için)
                        Map<String, Object> userMap = new java.util.HashMap<>();
                        userMap.put("id", story.getUser().getId());
                        userMap.put("username", username);
                        userMap.put("profilePictureUrl", profilePictureUrl);
                        map.put("user", userMap);
                    } else {
                        map.put("userId", 0);
                        map.put("username", "");
                        map.put("profilePictureUrl", "");
                        map.put("user", new java.util.HashMap<>());
                    }
                    map.put("imageUrl", story.getImageUrl() != null ? story.getImageUrl() : "");
                    map.put("caption", story.getCaption() != null ? story.getCaption() : "");
                    map.put("createdAt", story.getCreatedAt() != null ? story.getCreatedAt().toString() : "");
                    map.put("expiresAt", story.getExpiresAt() != null ? story.getExpiresAt().toString() : "");
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/friends")
    public ResponseEntity<List<Map<String, Object>>> getFriendsStories(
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
            
            List<Story> stories = storyService.getFriendsStories(userId);
            List<Map<String, Object>> response = stories.stream()
                .map(story -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", story.getId());
                    if (story.getUser() != null) {
                        map.put("userId", story.getUser().getId());
                        map.put("username", story.getUser().getUsername() != null ? story.getUser().getUsername() : "");
                        map.put("profilePictureUrl", story.getUser().getProfilePictureUrl() != null ? story.getUser().getProfilePictureUrl() : "");
                        
                        // User objesi (frontend uyumluluğu için)
                        Map<String, Object> userMap = new java.util.HashMap<>();
                        userMap.put("id", story.getUser().getId());
                        userMap.put("username", story.getUser().getUsername() != null ? story.getUser().getUsername() : "");
                        userMap.put("profilePictureUrl", story.getUser().getProfilePictureUrl() != null ? story.getUser().getProfilePictureUrl() : "");
                        map.put("user", userMap);
                    } else {
                        map.put("userId", 0);
                        map.put("username", "");
                        map.put("profilePictureUrl", "");
                        map.put("user", new java.util.HashMap<>());
                    }
                    map.put("imageUrl", story.getImageUrl() != null ? story.getImageUrl() : "");
                    map.put("caption", story.getCaption() != null ? story.getCaption() : "");
                    map.put("createdAt", story.getCreatedAt() != null ? story.getCreatedAt().toString() : "");
                    map.put("expiresAt", story.getExpiresAt() != null ? story.getExpiresAt().toString() : "");
                    // Current user'ın story'yi görüp görmediğini kontrol et
                    boolean hasViewed = storyService.hasUserViewedStory(story.getId(), userId);
                    map.put("hasViewed", hasViewed);
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @PostMapping("/{storyId}/view")
    public ResponseEntity<?> viewStory(
            @PathVariable Long storyId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).build();
            }
            
            String token = authHeader.substring(7);
            Long viewerId = jwtUtil.extractUserId(token);
            
            if (viewerId == null) {
                return ResponseEntity.status(401).build();
            }
            
            StoryView view = storyService.viewStory(storyId, viewerId);
            
            // Response'u manuel olarak oluştur (LAZY loading sorunlarını önlemek için)
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", view.getId());
            response.put("storyId", view.getStory().getId());
            response.put("viewerId", view.getViewer().getId());
            response.put("viewedAt", view.getViewedAt().toString());
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.error("Error viewing story {}: {}", storyId, e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Unexpected error viewing story {}: {}", storyId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Story görüntülenirken bir hata oluştu"));
        }
    }
    
    @GetMapping("/{storyId}/viewers")
    public ResponseEntity<List<Object>> getStoryViewers(
            @PathVariable Long storyId,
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
            
            List<Object> viewers = List.of(storyService.getStoryViewers(storyId).toArray());
            return ResponseEntity.ok(viewers);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @PostMapping("/{storyId}/comments")
    public ResponseEntity<?> addComment(
            @PathVariable Long storyId,
            @RequestBody Map<String, String> request,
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
            
            String content = request.get("content");
            if (content == null || content.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Comment content is required"));
            }
            
            com.example.mobilbackend.entity.StoryComment comment = storyService.addComment(storyId, userId, content.trim());
            
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", comment.getId());
            response.put("storyId", comment.getStory().getId());
            response.put("userId", comment.getUser().getId());
            response.put("username", comment.getUser().getUsername());
            response.put("profilePictureUrl", comment.getUser().getProfilePictureUrl() != null ? comment.getUser().getProfilePictureUrl() : "");
            response.put("content", comment.getContent());
            response.put("createdAt", comment.getCreatedAt().toString());
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/{storyId}/comments")
    public ResponseEntity<?> getStoryComments(
            @PathVariable Long storyId,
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
            
            List<com.example.mobilbackend.entity.StoryComment> comments = storyService.getStoryComments(storyId);
            List<Map<String, Object>> response = comments.stream()
                .map(comment -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", comment.getId());
                    map.put("storyId", comment.getStory().getId());
                    map.put("userId", comment.getUser().getId());
                    map.put("username", comment.getUser().getUsername());
                    map.put("profilePictureUrl", comment.getUser().getProfilePictureUrl() != null ? comment.getUser().getProfilePictureUrl() : "");
                    map.put("content", comment.getContent());
                    map.put("createdAt", comment.getCreatedAt().toString());
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.error("Error getting story comments for story {}: {}", storyId, e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Unexpected error getting story comments for story {}: {}", storyId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Yorumlar yüklenirken bir hata oluştu"));
        }
    }
    
    @PostMapping("/{storyId}/like")
    public ResponseEntity<?> likeStory(
            @PathVariable Long storyId,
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
            
            com.example.mobilbackend.entity.StoryLike like = storyService.likeStory(storyId, userId);
            
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", like.getId());
            response.put("storyId", like.getStory().getId());
            response.put("userId", like.getUser().getId());
            response.put("createdAt", like.getCreatedAt().toString());
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @DeleteMapping("/{storyId}/like")
    public ResponseEntity<?> unlikeStory(
            @PathVariable Long storyId,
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
            
            storyService.unlikeStory(storyId, userId);
            return ResponseEntity.ok(Map.of("message", "Story beğenisi kaldırıldı"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/{storyId}/likes/count")
    public ResponseEntity<Map<String, Long>> getStoryLikeCount(
            @PathVariable Long storyId,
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
            
            long count = storyService.getStoryLikeCount(storyId);
            return ResponseEntity.ok(Map.of("count", count));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/{storyId}/likes/check")
    public ResponseEntity<Map<String, Boolean>> checkStoryLike(
            @PathVariable Long storyId,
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
            
            boolean isLiked = storyService.isStoryLikedByUser(storyId, userId);
            return ResponseEntity.ok(Map.of("isLiked", isLiked));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @PostMapping("/{storyId}/messages")
    public ResponseEntity<?> sendStoryMessage(
            @PathVariable Long storyId,
            @RequestBody Map<String, String> request,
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
            
            String content = request.get("content");
            if (content == null || content.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Message content is required"));
            }
            
            Message message = messageService.sendStoryMessage(userId, storyId, content.trim());
            
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", message.getId());
            response.put("storyId", storyId);
            response.put("senderId", message.getSender().getId());
            response.put("senderUsername", message.getSender().getUsername());
            response.put("senderProfilePictureUrl", message.getSender().getProfilePictureUrl() != null ? message.getSender().getProfilePictureUrl() : "");
            response.put("content", message.getContent());
            response.put("createdAt", message.getCreatedAt().toString());
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Error sending story message: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Mesaj gönderilirken bir hata oluştu"));
        }
    }
    
    @GetMapping("/{storyId}/messages")
    public ResponseEntity<?> getStoryMessages(
            @PathVariable Long storyId,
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
            
            List<Message> messages = messageService.getStoryMessages(storyId, userId);
            List<Map<String, Object>> response = messages.stream()
                .map(message -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", message.getId());
                    map.put("storyId", storyId);
                    map.put("senderId", message.getSender().getId());
                    map.put("senderUsername", message.getSender().getUsername());
                    map.put("senderProfilePictureUrl", message.getSender().getProfilePictureUrl() != null ? message.getSender().getProfilePictureUrl() : "");
                    map.put("content", message.getContent());
                    map.put("createdAt", message.getCreatedAt().toString());
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Error getting story messages: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Mesajlar alınırken bir hata oluştu"));
        }
    }
    
    @DeleteMapping("/{storyId}")
    public ResponseEntity<?> deleteStory(
            @PathVariable Long storyId,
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
            
            storyService.deleteUserStory(storyId, userId);
            return ResponseEntity.ok(Map.of("message", "Story başarıyla silindi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Error deleting story {}: {}", storyId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Story silinirken bir hata oluştu"));
        }
    }
}

