package com.example.mobilbackend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "emotion_place_map")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmotionPlaceMap {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "emotion_id", nullable = false)
    private Emotion emotion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "place_tag_id", nullable = false)
    private PlaceTag placeTag;

    @Column(nullable = false)
    @Builder.Default
    private Float weight = 1.0f;

    @Column(columnDefinition = "TEXT")
    private String note;
}

