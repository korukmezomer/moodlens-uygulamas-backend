package com.example.mobilbackend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "place_tags")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlaceTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(unique = true, nullable = false)
    private String tag;

    @Column(columnDefinition = "TEXT")
    private String description;
}

