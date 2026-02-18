package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.EmotionPlaceMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmotionPlaceMapRepository extends JpaRepository<EmotionPlaceMap, Integer> {
    @Query("SELECT epm FROM EmotionPlaceMap epm WHERE epm.emotion.id = :emotionId")
    List<EmotionPlaceMap> findByEmotionId(@Param("emotionId") Short emotionId);
    
    @Query("SELECT epm FROM EmotionPlaceMap epm WHERE epm.emotion.key = :emotionKey")
    List<EmotionPlaceMap> findByEmotionKey(@Param("emotionKey") String emotionKey);
}

