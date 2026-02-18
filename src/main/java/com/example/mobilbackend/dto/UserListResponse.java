package com.example.mobilbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserListResponse {
    private Long id;
    private String username;
    private String email;
    private String role;
    private LocalDateTime createdAt;
    private Long emotionLogCount;
    private Long recommendationCount;
    private Long favoriteCount;
    private Long visitCount;
    private Boolean isActive;
    private LocalDateTime lastActiveAt;
}

