package com.example.mobilbackend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "favorites", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "place_external_id"}),
       indexes = {
           @Index(name = "idx_favorites_user_id", columnList = "user_id"),
           @Index(name = "idx_favorites_created_at", columnList = "created_at DESC")
       })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Favorite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "place_external_id", nullable = false)
    private String placeExternalId; // Google Places ID

    @Column(name = "place_name", nullable = false)
    private String placeName;

    @Column(name = "place_category")
    private String placeCategory;

    @Column(nullable = false, columnDefinition = "NUMERIC(9,6)")
    private Double latitude;

    @Column(nullable = false, columnDefinition = "NUMERIC(9,6)")
    private Double longitude;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Column(columnDefinition = "NUMERIC(3,2)")
    private Double rating;

    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}

