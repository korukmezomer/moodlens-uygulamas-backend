package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.AuthResponse;
import com.example.mobilbackend.dto.LoginRequest;
import com.example.mobilbackend.dto.RegisterRequest;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.entity.UserPreferences;
import com.example.mobilbackend.repository.UserPreferencesRepository;
import com.example.mobilbackend.repository.UserRepository;
import com.example.mobilbackend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final UserPreferencesRepository userPreferencesRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${app.photo.upload-dir:uploads/photos}")
    private String uploadDir;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Kullanıcı adı kontrolü
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already exists");
        }

        // Email kontrolü
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        // Kullanıcı oluştur
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .hashedPassword(passwordEncoder.encode(request.getPassword()))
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

        // JWT token oluştur
        String token = jwtUtil.generateToken(user.getUsername(), user.getId(), user.getRole());

        log.info("User registered: {}", user.getUsername());

        return AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .email(user.getEmail())
                .userId(user.getId())
                .role(user.getRole())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        // Kullanıcıyı bul (username veya email ile)
        User user = userRepository.findByUsername(request.getUsernameOrEmail())
                .orElse(userRepository.findByEmail(request.getUsernameOrEmail())
                        .orElseThrow(() -> new RuntimeException("Invalid credentials")));

        // Şifre kontrolü
        if (!passwordEncoder.matches(request.getPassword(), user.getHashedPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        // Last active güncelle
        user.setLastActiveAt(LocalDateTime.now());
        userRepository.save(user);

        // JWT token oluştur
        String token = jwtUtil.generateToken(user.getUsername(), user.getId(), user.getRole());

        log.info("User logged in: {}", user.getUsername());

        return AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .email(user.getEmail())
                .userId(user.getId())
                .role(user.getRole())
                .build();
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Mevcut şifre kontrolü
        if (!passwordEncoder.matches(currentPassword, user.getHashedPassword())) {
            throw new RuntimeException("Current password is incorrect");
        }

        // Yeni şifreyi hash'le ve kaydet
        user.setHashedPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        log.info("Password changed for user: {}", user.getUsername());
    }

    @Transactional
    public User createAdminUser(String username, String email, String password) {
        // Kullanıcı adı kontrolü
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username already exists");
        }

        // Email kontrolü
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists");
        }

        // Admin kullanıcı oluştur
        User adminUser = User.builder()
                .username(username)
                .email(email)
                .hashedPassword(passwordEncoder.encode(password))
                .role("ADMIN")
                .consentFace(false)
                .consentLocation(false)
                .build();

        adminUser = userRepository.save(adminUser);

        // Varsayılan tercihleri oluştur
        UserPreferences preferences = UserPreferences.builder()
                .user(adminUser)
                .preferQuiet(true)
                .maxDistanceMeters(5000)
                .build();
        userPreferencesRepository.save(preferences);

        log.info("Admin user created: {} ({})", adminUser.getUsername(), adminUser.getEmail());

        return adminUser;
    }

    @Transactional
    public String updateProfilePicture(Long userId, MultipartFile file) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (file == null || file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }

        // Dosya uzantısı kontrolü
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !isValidImageFile(originalFilename)) {
            throw new RuntimeException("Invalid file type. Only images are allowed.");
        }

        try {
            // Upload dizinini oluştur
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Benzersiz dosya adı oluştur
            String fileExtension = getFileExtension(originalFilename);
            String uniqueFileName = "profile_" + userId + "_" + UUID.randomUUID().toString() + fileExtension;
            Path filePath = uploadPath.resolve(uniqueFileName);

            // Dosyayı kaydet
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // URL oluştur (basit bir path, production'da CDN veya static file server kullanılabilir)
            String profilePictureUrl = "/uploads/photos/" + uniqueFileName;

            // Kullanıcının profil fotoğrafını güncelle
            user.setProfilePictureUrl(profilePictureUrl);
            userRepository.save(user);

            log.info("Profile picture updated for user: {} ({})", user.getUsername(), profilePictureUrl);

            return profilePictureUrl;
        } catch (IOException e) {
            log.error("Error uploading profile picture: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to upload profile picture: " + e.getMessage());
        }
    }

    private boolean isValidImageFile(String filename) {
        String extension = getFileExtension(filename).toLowerCase();
        return extension.equals(".jpg") || extension.equals(".jpeg") || 
               extension.equals(".png") || extension.equals(".gif") || 
               extension.equals(".webp");
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        return lastDotIndex > 0 ? filename.substring(lastDotIndex) : "";
    }
}

