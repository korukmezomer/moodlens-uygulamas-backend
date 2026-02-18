package com.example.mobilbackend.controller;

import com.example.mobilbackend.dto.PhotoResponse;
import com.example.mobilbackend.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/photos")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PhotoController {

    private final PhotoService photoService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoResponse> uploadPhoto(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "device", required = false) String device,
            Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new RuntimeException("Authentication required");
        }
        Long userId = getUserIdFromAuth(authentication);
        PhotoResponse response = photoService.uploadPhoto(userId, file, device);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{photoId}")
    public ResponseEntity<PhotoResponse> getPhoto(
            @PathVariable Long photoId,
            Authentication authentication) {
        Long userId = getUserIdFromAuth(authentication);
        PhotoResponse response = photoService.getPhoto(photoId, userId);
        return ResponseEntity.ok(response);
    }

    private Long getUserIdFromAuth(Authentication authentication) {
        return (Long) authentication.getPrincipal();
    }
}

