package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Story;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface StoryRepository extends JpaRepository<Story, Long> {
    
    @Query("SELECT s FROM Story s LEFT JOIN FETCH s.user WHERE s.user.id = :userId AND s.expiresAt > :now ORDER BY s.createdAt DESC")
    List<Story> findActiveStoriesByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);
    
    @Query("SELECT s FROM Story s LEFT JOIN FETCH s.user WHERE s.user.id IN :friendIds AND s.expiresAt > :now ORDER BY s.createdAt DESC")
    List<Story> findActiveStoriesByFriendIds(@Param("friendIds") List<Long> friendIds, @Param("now") LocalDateTime now);
    
    @Query("SELECT s FROM Story s WHERE s.expiresAt < :now")
    List<Story> findExpiredStories(@Param("now") LocalDateTime now);
    
    @Query("SELECT s FROM Story s LEFT JOIN FETCH s.user ORDER BY s.createdAt DESC")
    List<Story> findAllByOrderByCreatedAtDesc();
    
    @Query("SELECT s FROM Story s LEFT JOIN FETCH s.user WHERE s.user.id = :userId ORDER BY s.createdAt DESC")
    List<Story> findByUserIdWithUserOrderByCreatedAtDesc(@Param("userId") Long userId);
    
    // Spring Data JPA method - used by getUserStories in StoryService
    @Query("SELECT s FROM Story s LEFT JOIN FETCH s.user WHERE s.user.id = :userId ORDER BY s.createdAt DESC")
    List<Story> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);
}

