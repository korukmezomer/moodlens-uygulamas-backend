package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.StoryLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StoryLikeRepository extends JpaRepository<StoryLike, Long> {
    
    Optional<StoryLike> findByStoryIdAndUserId(Long storyId, Long userId);
    
    List<StoryLike> findByStoryId(Long storyId);
    
    boolean existsByStoryIdAndUserId(Long storyId, Long userId);
    
    long countByStoryId(Long storyId);
    
    @Query("SELECT sl.user.id FROM StoryLike sl WHERE sl.story.id = :storyId")
    List<Long> findUserIdsByStoryId(@Param("storyId") Long storyId);
    
    void deleteByStoryId(Long storyId);
}

