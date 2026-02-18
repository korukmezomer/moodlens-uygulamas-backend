package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Emotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmotionRepository extends JpaRepository<Emotion, Short> {
    Optional<Emotion> findByKey(String key);
}

