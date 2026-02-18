package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.UserListResponse;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.entity.UserPreferences;
import com.example.mobilbackend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminUserService {

    private final UserRepository userRepository;
    private final UserPreferencesRepository userPreferencesRepository;
    private final EmotionLogRepository emotionLogRepository;
    private final RecommendationRepository recommendationRepository;
    private final FavoriteRepository favoriteRepository;
    private final PlaceVisitRepository placeVisitRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UserListResponse> getAllUsers() {
        List<User> users = userRepository.findAll();
        
        return users.stream()
                .map(user -> {
                    long emotionLogCount = emotionLogRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).size();
                    long recommendationCount = recommendationRepository.findByUserIdOrderByScoreDesc(user.getId()).size();
                    long favoriteCount = favoriteRepository.countByUserId(user.getId());
                    long visitCount = placeVisitRepository.findByUserIdOrderByVisitedAtDesc(user.getId()).size();
                    
                    return UserListResponse.builder()
                            .id(user.getId())
                            .username(user.getUsername())
                            .email(user.getEmail())
                            .role(user.getRole())
                            .createdAt(user.getCreatedAt())
                            .lastActiveAt(user.getLastActiveAt())
                            .emotionLogCount(emotionLogCount)
                            .recommendationCount(recommendationCount)
                            .favoriteCount(favoriteCount)
                            .visitCount(visitCount)
                            .isActive(true) // Şimdilik hepsi aktif
                            .build();
                })
                .collect(Collectors.toList());
    }

    public UserListResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        long emotionLogCount = emotionLogRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).size();
        long recommendationCount = recommendationRepository.findByUserIdOrderByScoreDesc(user.getId()).size();
        long favoriteCount = favoriteRepository.countByUserId(user.getId());
        long visitCount = placeVisitRepository.findByUserIdOrderByVisitedAtDesc(user.getId()).size();
        
        return UserListResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .lastActiveAt(user.getLastActiveAt())
                .emotionLogCount(emotionLogCount)
                .recommendationCount(recommendationCount)
                .favoriteCount(favoriteCount)
                .visitCount(visitCount)
                .isActive(true)
                .build();
    }

    @Transactional
    public User createUser(String username, String email, String password, String role) {
        // Kullanıcı adı kontrolü
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username already exists");
        }

        // Email kontrolü
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists");
        }

        // Rol kontrolü
        if (role == null || role.isEmpty()) {
            role = "USER";
        }

        // Kullanıcı oluştur
        User user = User.builder()
                .username(username)
                .email(email)
                .hashedPassword(passwordEncoder.encode(password))
                .role(role)
                .consentFace(false)
                .consentLocation(false)
                .build();

        user = userRepository.save(user);

        // Varsayılan tercihleri oluştur
        UserPreferences preferences = UserPreferences.builder()
                .user(user)
                .preferQuiet(true)
                .maxDistanceMeters(5000)
                .build();
        userPreferencesRepository.save(preferences);

        log.info("User created by admin: {} ({})", user.getUsername(), user.getEmail());
        return user;
    }

    @Transactional
    public User updateUser(Long userId, Map<String, Object> updates) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (updates.containsKey("username")) {
            String newUsername = (String) updates.get("username");
            if (!user.getUsername().equals(newUsername) && userRepository.existsByUsername(newUsername)) {
                throw new RuntimeException("Username already exists");
            }
            user.setUsername(newUsername);
        }

        if (updates.containsKey("email")) {
            String newEmail = (String) updates.get("email");
            if (!user.getEmail().equals(newEmail) && userRepository.existsByEmail(newEmail)) {
                throw new RuntimeException("Email already exists");
            }
            user.setEmail(newEmail);
        }

        if (updates.containsKey("password")) {
            String newPassword = (String) updates.get("password");
            user.setHashedPassword(passwordEncoder.encode(newPassword));
        }

        if (updates.containsKey("role")) {
            user.setRole((String) updates.get("role"));
        }

        user = userRepository.save(user);
        log.info("User updated by admin: {} ({})", user.getUsername(), user.getEmail());
        return user;
    }

    @Transactional
    public void deleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Admin kullanıcıyı silmeyi engelle
        if ("ADMIN".equals(user.getRole())) {
            throw new RuntimeException("Cannot delete admin user");
        }

        // İlişkili verileri sil (cascade delete yoksa)
        userPreferencesRepository.findByUserId(userId).ifPresent(pref -> {
            userPreferencesRepository.delete(pref);
        });
        
        userRepository.delete(user);
        log.info("User deleted by admin: {} ({})", user.getUsername(), user.getEmail());
    }
}

