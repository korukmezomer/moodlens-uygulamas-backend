package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Message;
import com.example.mobilbackend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    
    @Query("SELECT m FROM Message m LEFT JOIN FETCH m.story LEFT JOIN FETCH m.sender LEFT JOIN FETCH m.receiver WHERE (m.sender.id = :userId AND m.receiver.id = :otherUserId) OR (m.sender.id = :otherUserId AND m.receiver.id = :userId) ORDER BY m.createdAt DESC")
    Page<Message> findConversation(@Param("userId") Long userId, @Param("otherUserId") Long otherUserId, Pageable pageable);
    
    @Query("SELECT m FROM Message m WHERE m.receiver.id = :userId AND m.isRead = false")
    List<Message> findUnreadMessages(@Param("userId") Long userId);
    
    @Query("SELECT DISTINCT m.receiver FROM Message m WHERE m.sender.id = :userId")
    List<User> findConversationPartnersAsReceiver(@Param("userId") Long userId);
    
    @Query("SELECT DISTINCT m.sender FROM Message m WHERE m.receiver.id = :userId")
    List<User> findConversationPartnersAsSender(@Param("userId") Long userId);
    
    @Query("SELECT COUNT(m) FROM Message m WHERE m.receiver.id = :userId AND m.isRead = false")
    Long countUnreadMessages(@Param("userId") Long userId);
    
    @Query("SELECT m FROM Message m WHERE m.story.id = :storyId ORDER BY m.createdAt ASC")
    List<Message> findByStoryId(@Param("storyId") Long storyId);
    
    @Query("SELECT m FROM Message m WHERE (m.sender.id = :userId AND m.receiver.id = :otherUserId) OR (m.sender.id = :otherUserId AND m.receiver.id = :userId)")
    List<Message> findConversationMessages(@Param("userId") Long userId, @Param("otherUserId") Long otherUserId);
    
    @Modifying
    @Transactional
    @Query("DELETE FROM Message m WHERE m.story.id = :storyId")
    void deleteByStoryId(@Param("storyId") Long storyId);
}

