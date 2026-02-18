package com.example.mobilbackend.controller;

import com.example.mobilbackend.entity.FriendRequest;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.service.FriendService;
import com.example.mobilbackend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/friends")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class FriendController {
    
    private final FriendService friendService;
    private final JwtUtil jwtUtil;
    
    @PostMapping("/request")
    public ResponseEntity<?> sendFriendRequest(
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
            
            Long receiverId = Long.valueOf(request.get("userId").toString());
            FriendRequest friendRequest = friendService.sendFriendRequest(senderId, receiverId);
            return ResponseEntity.ok(Map.of(
                "id", friendRequest.getId(),
                "message", "Arkadaşlık isteği gönderildi"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PostMapping("/accept")
    public ResponseEntity<?> acceptFriendRequest(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.of("error", "Authorization header is missing"));
            }
            
            String token = authHeader.substring(7);
            Long receiverId = jwtUtil.extractUserId(token);
            
            if (receiverId == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
            }
            
            Long senderId = Long.valueOf(request.get("senderId").toString());
            friendService.acceptFriendRequest(receiverId, senderId);
            return ResponseEntity.ok(Map.of("message", "Arkadaşlık isteği kabul edildi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PostMapping("/reject")
    public ResponseEntity<?> rejectFriendRequest(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401).body(Map.of("error", "Authorization header is missing"));
            }
            
            String token = authHeader.substring(7);
            Long receiverId = jwtUtil.extractUserId(token);
            
            if (receiverId == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Invalid token"));
            }
            
            Long senderId = Long.valueOf(request.get("senderId").toString());
            friendService.rejectFriendRequest(receiverId, senderId);
            return ResponseEntity.ok(Map.of("message", "Arkadaşlık isteği reddedildi"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getFriends(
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
            
            List<User> friends = friendService.getFriends(userId);
            List<Map<String, Object>> response = friends.stream()
                .map(user -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", user.getId());
                    map.put("userId", user.getId());
                    map.put("username", user.getUsername());
                    map.put("email", user.getEmail() != null ? user.getEmail() : "");
                    map.put("profilePictureUrl", user.getProfilePictureUrl() != null ? user.getProfilePictureUrl() : "");
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
    
    @GetMapping("/requests")
    public ResponseEntity<List<Map<String, Object>>> getPendingRequests(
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
            
            List<FriendRequest> requests = friendService.getReceivedRequests(userId);
            List<Map<String, Object>> response = requests.stream()
                .map(req -> {
                    Map<String, Object> map = new java.util.HashMap<>();
                    map.put("id", req.getId());
                    map.put("sender", Map.of(
                        "id", req.getSender().getId(),
                        "username", req.getSender().getUsername(),
                        "email", req.getSender().getEmail() != null ? req.getSender().getEmail() : "",
                        "profilePictureUrl", req.getSender().getProfilePictureUrl() != null ? req.getSender().getProfilePictureUrl() : ""
                    ));
                    map.put("createdAt", req.getCreatedAt());
                    return map;
                })
                .collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error getting friend requests for user {}: {}", userId != null ? userId : "unknown", e.getMessage(), e);
            return ResponseEntity.badRequest().body(List.of());
        }
    }
    
    @DeleteMapping("/{friendId}")
    public ResponseEntity<?> removeFriend(
            @PathVariable Long friendId,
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
            
            friendService.removeFriend(userId, friendId);
            return ResponseEntity.ok(Map.of("message", "Arkadaşlık kaldırıldı"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/check/{friendId}")
    public ResponseEntity<Map<String, Boolean>> checkFriendship(
            @PathVariable Long friendId,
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
            
            boolean areFriends = friendService.areFriends(userId, friendId);
            return ResponseEntity.ok(Map.of("areFriends", areFriends));
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }
}

