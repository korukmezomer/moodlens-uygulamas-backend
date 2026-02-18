package com.example.mobilbackend.service;

import com.example.mobilbackend.dto.PhotoResponse;
import com.example.mobilbackend.entity.Photo;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.PhotoRepository;
import com.example.mobilbackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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
public class PhotoService {

    private final PhotoRepository photoRepository;
    private final UserRepository userRepository;

    @Value("${app.photo.upload-dir:uploads/photos}")
    private String uploadDir;

    @Transactional
    public PhotoResponse uploadPhoto(Long userId, MultipartFile file, String device) {
        // User kontrolü
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Dosya kontrolü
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
            String uniqueFileName = UUID.randomUUID().toString() + fileExtension;
            Path filePath = uploadPath.resolve(uniqueFileName);

            // Dosyayı kaydet
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Photo entity oluştur
            Photo photo = Photo.builder()
                    .user(user)
                    .storagePath(filePath.toString())
                    .takenAt(LocalDateTime.now())
                    .device(device != null ? device : "unknown")
                    .width(null) // İleride image processing ile eklenebilir
                    .height(null) // İleride image processing ile eklenebilir
                    .build();

            photo = photoRepository.save(photo);

            log.info("Photo uploaded successfully: photoId={}, userId={}, path={}", 
                    photo.getId(), userId, filePath);

            return PhotoResponse.builder()
                    .id(photo.getId())
                    .storagePath(photo.getStoragePath())
                    .takenAt(photo.getTakenAt())
                    .device(photo.getDevice())
                    .width(photo.getWidth())
                    .height(photo.getHeight())
                    .build();

        } catch (IOException e) {
            log.error("Error uploading photo: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to upload photo: " + e.getMessage());
        }
    }

    public PhotoResponse getPhoto(Long photoId, Long userId) {
        Photo photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new RuntimeException("Photo not found"));

        // Kullanıcı kontrolü
        if (!photo.getUser().getId().equals(userId)) {
            throw new RuntimeException("Unauthorized access to photo");
        }

        return PhotoResponse.builder()
                .id(photo.getId())
                .storagePath(photo.getStoragePath())
                .takenAt(photo.getTakenAt())
                .device(photo.getDevice())
                .width(photo.getWidth())
                .height(photo.getHeight())
                .build();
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
}

