package com.example.mobilbackend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "place_visits", indexes = {
    @Index(name = "idx_place_visits_user_date", columnList = "user_id, visited_at DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlaceVisit {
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

    @Column(name = "visited_at", nullable = false)
    private LocalDateTime visitedAt;

    @Column
    private Integer rating; // 1-5 arası

    @Column(columnDefinition = "TEXT")
    private String review;

    @PrePersist
    protected void onCreate() {
        if (visitedAt == null) {
            visitedAt = LocalDateTime.now();
        }
    }
}

