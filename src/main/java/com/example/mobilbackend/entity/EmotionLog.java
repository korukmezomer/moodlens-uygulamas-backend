package com.example.mobilbackend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "emotion_logs", indexes = {
    @Index(name = "idx_emotion_logs_user_created", columnList = "user_id, created_at DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmotionLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "photo_id")
    private Photo photo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "detected_emotion_id", nullable = false)
    private Emotion detectedEmotion;

    @Column(nullable = false)
    private Float confidence;

    @Column(name = "raw_output", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String rawOutput;

    @Column(nullable = false, columnDefinition = "NUMERIC(9,6)")
    private Double latitude;

    @Column(nullable = false, columnDefinition = "NUMERIC(9,6)")
    private Double longitude;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

