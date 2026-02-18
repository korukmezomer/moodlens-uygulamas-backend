package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.EmotionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmotionLogRepository extends JpaRepository<EmotionLog, Long> {
    @Query("SELECT el FROM EmotionLog el JOIN FETCH el.detectedEmotion WHERE el.user.id = :userId ORDER BY el.createdAt DESC")
    List<EmotionLog> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);
    
    @Query("SELECT el FROM EmotionLog el JOIN FETCH el.detectedEmotion WHERE el.user.id = :userId ORDER BY el.createdAt DESC")
    List<EmotionLog> findRecentByUserId(@Param("userId") Long userId, org.springframework.data.domain.Pageable pageable);
    
    @Query("SELECT el FROM EmotionLog el LEFT JOIN FETCH el.detectedEmotion LEFT JOIN FETCH el.user ORDER BY el.createdAt DESC")
    List<EmotionLog> findAllWithEmotionAndUser();
}

