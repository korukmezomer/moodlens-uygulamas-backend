package com.example.mobilbackend.service;

import com.example.mobilbackend.entity.Story;
import com.example.mobilbackend.entity.StoryComment;
import com.example.mobilbackend.entity.StoryLike;
import com.example.mobilbackend.entity.StoryView;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.FriendRepository;
import com.example.mobilbackend.repository.MessageRepository;
import com.example.mobilbackend.repository.StoryCommentRepository;
import com.example.mobilbackend.repository.StoryLikeRepository;
import com.example.mobilbackend.repository.StoryRepository;
import com.example.mobilbackend.repository.StoryViewRepository;
import com.example.mobilbackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoryService {
    
    private final StoryRepository storyRepository;
    private final StoryViewRepository storyViewRepository;
    private final StoryCommentRepository storyCommentRepository;
    private final StoryLikeRepository storyLikeRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final FriendRepository friendRepository;
    private final NotificationService notificationService;
    
    @Transactional
    public Story createStory(Long userId, String imageUrl, String caption) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        Story story = Story.builder()
            .user(user)
            .imageUrl(imageUrl)
            .caption(caption)
            .expiresAt(LocalDateTime.now().plusHours(24))
            .build();
        
        story = storyRepository.save(story);
        
        // Arkadaşlarına bildirim gönder
        try {
            List<User> friends = friendRepository.findFriendsByUserId(userId);
            friends.addAll(friendRepository.findFriendsByFriendId(userId));
            
            for (User friend : friends.stream().distinct().collect(Collectors.toList())) {
                notificationService.createNotification(
                    friend.getId(),
                    "STORY",
                    "Yeni Story",
                    user.getUsername() + " yeni bir story paylaştı",
                    userId,
                    story.getId()
                );
            }
        } catch (Exception e) {
            log.error("Bildirim oluşturulurken hata: {}", e.getMessage());
        }
        
        return story;
    }
    
    public List<Story> getUserStories(Long userId) {
        return storyRepository.findActiveStoriesByUserId(userId, LocalDateTime.now());
    }
    
    public List<Story> getFriendsStories(Long userId) {
        // Arkadaşları bul
        List<User> friends = friendRepository.findFriendsByUserId(userId);
        friends.addAll(friendRepository.findFriendsByFriendId(userId));
        List<Long> friendIds = friends.stream()
            .map(User::getId)
            .distinct()
            .collect(Collectors.toList());
        
        if (friendIds.isEmpty()) {
            return List.of();
        }
        
        return storyRepository.findActiveStoriesByFriendIds(friendIds, LocalDateTime.now());
    }
    
    @Transactional
    public StoryView viewStory(Long storyId, Long viewerId) {
        Story story = storyRepository.findById(storyId)
            .orElseThrow(() -> new RuntimeException("Story bulunamadı"));
        
        // Story'nin expired olup olmadığını kontrol et
        if (story.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Story'nin süresi dolmuş");
        }
        
        User viewer = userRepository.findById(viewerId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        // Zaten görüntülenmiş mi kontrol et
        Optional<StoryView> existingView = storyViewRepository.findByStoryIdAndViewerId(storyId, viewerId);
        if (existingView.isPresent()) {
            return existingView.get();
        }
        
        StoryView view = StoryView.builder()
            .story(story)
            .viewer(viewer)
            .build();
        
        return storyViewRepository.save(view);
    }
    
    @Transactional
    public void deleteExpiredStories() {
        List<Story> expiredStories = storyRepository.findExpiredStories(LocalDateTime.now());
        storyRepository.deleteAll(expiredStories);
        log.info("{} expired story silindi", expiredStories.size());
    }
    
    public boolean hasUserViewedStory(Long storyId, Long userId) {
        return storyViewRepository.existsByStoryIdAndViewerId(storyId, userId);
    }
    
    public List<User> getStoryViewers(Long storyId) {
        return storyViewRepository.findViewersByStoryId(storyId);
    }
    
    @Transactional
    public StoryComment addComment(Long storyId, Long userId, String content) {
        Story story = storyRepository.findById(storyId)
            .orElseThrow(() -> new RuntimeException("Story bulunamadı"));
        
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        StoryComment comment = StoryComment.builder()
            .story(story)
            .user(user)
            .content(content)
            .build();
        
        return storyCommentRepository.save(comment);
    }
    
    public List<StoryComment> getStoryComments(Long storyId) {
        // Story'nin var olup olmadığını kontrol et
        if (!storyRepository.existsById(storyId)) {
            throw new RuntimeException("Story bulunamadı");
        }
        return storyCommentRepository.findCommentsByStoryId(storyId);
    }
    
    public long getStoryCommentCount(Long storyId) {
        return storyCommentRepository.countByStoryId(storyId);
    }
    
    @Transactional
    public StoryLike likeStory(Long storyId, Long userId) {
        Story story = storyRepository.findById(storyId)
            .orElseThrow(() -> new RuntimeException("Story bulunamadı"));
        
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        // Zaten beğenilmiş mi kontrol et
        if (storyLikeRepository.existsByStoryIdAndUserId(storyId, userId)) {
            return storyLikeRepository.findByStoryIdAndUserId(storyId, userId)
                .orElseThrow();
        }
        
        StoryLike like = StoryLike.builder()
            .story(story)
            .user(user)
            .build();
        
        return storyLikeRepository.save(like);
    }
    
    @Transactional
    public void unlikeStory(Long storyId, Long userId) {
        StoryLike like = storyLikeRepository.findByStoryIdAndUserId(storyId, userId)
            .orElseThrow(() -> new RuntimeException("Beğeni bulunamadı"));
        
        storyLikeRepository.delete(like);
    }
    
    public long getStoryLikeCount(Long storyId) {
        return storyLikeRepository.countByStoryId(storyId);
    }
    
    public boolean isStoryLikedByUser(Long storyId, Long userId) {
        return storyLikeRepository.existsByStoryIdAndUserId(storyId, userId);
    }
    
    @Transactional(readOnly = true)
    public List<Story> getAllStories() {
        return storyRepository.findAllByOrderByCreatedAtDesc();
    }
    
    @Transactional(readOnly = true)
    public List<Story> getAllUserStories(Long userId) {
        return storyRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
    
    @Transactional
    public void deleteStory(Long storyId) {
        Story story = storyRepository.findById(storyId)
            .orElseThrow(() -> new RuntimeException("Story bulunamadı"));
        
        // İlişkili verileri sil
        storyViewRepository.deleteByStoryId(storyId);
        storyCommentRepository.deleteByStoryId(storyId);
        storyLikeRepository.deleteByStoryId(storyId);
        // Story'ye bağlı mesajları sil
        messageRepository.deleteByStoryId(storyId);
        
        storyRepository.delete(story);
        log.info("Story {} silindi", storyId);
    }
    
    @Transactional
    public void deleteUserStory(Long storyId, Long userId) {
        Story story = storyRepository.findById(storyId)
            .orElseThrow(() -> new RuntimeException("Story bulunamadı"));
        
        // Sadece story sahibi silebilir
        if (!story.getUser().getId().equals(userId)) {
            throw new RuntimeException("Bu story'yi silme yetkiniz yok");
        }
        
        // İlişkili verileri sil
        storyViewRepository.deleteByStoryId(storyId);
        storyCommentRepository.deleteByStoryId(storyId);
        storyLikeRepository.deleteByStoryId(storyId);
        // Story'ye bağlı mesajları sil
        messageRepository.deleteByStoryId(storyId);
        
        storyRepository.delete(story);
        log.info("Story {} kullanıcı {} tarafından silindi", storyId, userId);
    }
    
    public long getStoryViewCount(Long storyId) {
        return storyViewRepository.countByStoryId(storyId);
    }
}

