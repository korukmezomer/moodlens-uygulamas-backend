package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Story;
import com.example.mobilbackend.entity.StoryView;
import com.example.mobilbackend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StoryViewRepository extends JpaRepository<StoryView, Long> {
    
    Optional<StoryView> findByStoryIdAndViewerId(Long storyId, Long viewerId);
    
    List<StoryView> findByStoryId(Long storyId);
    
    @Query("SELECT sv.viewer FROM StoryView sv WHERE sv.story.id = :storyId")
    List<User> findViewersByStoryId(@Param("storyId") Long storyId);
    
    boolean existsByStoryIdAndViewerId(Long storyId, Long viewerId);
    
    void deleteByStoryId(Long storyId);
    
    long countByStoryId(Long storyId);
}

