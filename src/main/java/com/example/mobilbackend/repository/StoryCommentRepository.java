package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.StoryComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StoryCommentRepository extends JpaRepository<StoryComment, Long> {
    
    List<StoryComment> findByStoryIdOrderByCreatedAtDesc(Long storyId);
    
    @Query("SELECT sc FROM StoryComment sc JOIN FETCH sc.user WHERE sc.story.id = :storyId ORDER BY sc.createdAt DESC")
    List<StoryComment> findCommentsByStoryId(@Param("storyId") Long storyId);
    
    long countByStoryId(Long storyId);
    
    void deleteByStoryId(Long storyId);
}

