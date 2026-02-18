package com.example.mobilbackend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "emotions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Emotion {
    @Id
    @Column(name = "id")
    private Short id;

    @Column(unique = true, nullable = false)
    private String key;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(columnDefinition = "TEXT")
    private String description;
}

