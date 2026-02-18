package com.example.mobilbackend.service;

import com.example.mobilbackend.entity.Message;
import com.example.mobilbackend.entity.Story;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.MessageRepository;
import com.example.mobilbackend.repository.StoryRepository;
import com.example.mobilbackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {
    
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final StoryRepository storyRepository;
    private final NotificationService notificationService;
    
    @Transactional
    public Message sendMessage(Long senderId, Long receiverId, String content) {
        if (senderId.equals(receiverId)) {
            throw new RuntimeException("Kendi kendinize mesaj gönderemezsiniz");
        }
        
        User sender = userRepository.findById(senderId)
            .orElseThrow(() -> new RuntimeException("Gönderen kullanıcı bulunamadı"));
        
        User receiver = userRepository.findById(receiverId)
            .orElseThrow(() -> new RuntimeException("Alıcı kullanıcı bulunamadı"));
        
        Message message = Message.builder()
            .sender(sender)
            .receiver(receiver)
            .content(content)
            .isRead(false)
            .build();
        
        return messageRepository.save(message);
    }
    
    public Page<Message> getConversation(Long userId, Long otherUserId, Pageable pageable) {
        return messageRepository.findConversation(userId, otherUserId, pageable);
    }
    
    @Transactional
    public void markAsRead(Long messageId, Long userId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Mesaj bulunamadı"));
        
        if (message.getReceiver().getId().equals(userId)) {
            message.setIsRead(true);
            messageRepository.save(message);
        }
    }
    
    @Transactional
    public void markConversationAsRead(Long userId, Long otherUserId) {
        List<Message> unreadMessages = messageRepository.findUnreadMessages(userId);
        unreadMessages.stream()
            .filter(m -> m.getSender().getId().equals(otherUserId))
            .forEach(m -> {
                m.setIsRead(true);
                messageRepository.save(m);
            });
    }
    
    public Long getUnreadCount(Long userId) {
        return messageRepository.countUnreadMessages(userId);
    }
    
    public List<User> getConversations(Long userId) {
        List<User> receivers = messageRepository.findConversationPartnersAsReceiver(userId);
        List<User> senders = messageRepository.findConversationPartnersAsSender(userId);
        
        // Combine and remove duplicates
        java.util.Set<User> uniquePartners = new java.util.HashSet<>(receivers);
        uniquePartners.addAll(senders);
        
        return new java.util.ArrayList<>(uniquePartners);
    }
    
    public User getOtherUser(Long userId, Long otherUserId) {
        return userRepository.findById(otherUserId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
    }
    
    @Transactional
    public void deleteMessage(Long messageId, Long userId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new RuntimeException("Mesaj bulunamadı"));
        
        // Sadece mesajın göndereni veya alıcısı silebilir
        if (!message.getSender().getId().equals(userId) && !message.getReceiver().getId().equals(userId)) {
            throw new RuntimeException("Bu mesajı silme yetkiniz yok");
        }
        
        messageRepository.delete(message);
    }
    
    @Transactional
    public void deleteMessages(List<Long> messageIds, Long userId) {
        for (Long messageId : messageIds) {
            deleteMessage(messageId, userId);
        }
    }
    
    @Transactional
    public void deleteConversation(Long userId, Long otherUserId) {
        // Kullanıcı ile diğer kullanıcı arasındaki tüm mesajları sil
        List<Message> messages = messageRepository.findConversationMessages(userId, otherUserId);
        messageRepository.deleteAll(messages);
    }
    
    @Transactional
    public Message sendStoryMessage(Long senderId, Long storyId, String content) {
        User sender = userRepository.findById(senderId)
            .orElseThrow(() -> new RuntimeException("Gönderen kullanıcı bulunamadı"));
        
        Story story = storyRepository.findById(storyId)
            .orElseThrow(() -> new RuntimeException("Story bulunamadı"));
        
        User receiver = story.getUser();
        
        if (senderId.equals(receiver.getId())) {
            throw new RuntimeException("Kendi story'nize mesaj gönderemezsiniz");
        }
        
        Message message = Message.builder()
            .sender(sender)
            .receiver(receiver)
            .story(story)
            .content(content)
            .isRead(false)
            .build();
        
        message = messageRepository.save(message);
        
        // Story sahibine bildirim gönder
        try {
            notificationService.createNotification(
                receiver.getId(),
                "STORY_MESSAGE",
                "Hikayene Yanıt",
                sender.getUsername() + " hikayene yanıt verdi",
                senderId,
                storyId
            );
        } catch (Exception e) {
            log.error("Story mesajı bildirimi oluşturulurken hata: {}", e.getMessage());
        }
        
        // Admin log
        log.info("Story mesajı gönderildi - Gönderen: {} (ID: {}), Alıcı: {} (ID: {}), Story ID: {}, Mesaj: {}", 
            sender.getUsername(), senderId, receiver.getUsername(), receiver.getId(), storyId, content);
        
        return message;
    }
    
    public List<Message> getStoryMessages(Long storyId, Long userId) {
        Story story = storyRepository.findById(storyId)
            .orElseThrow(() -> new RuntimeException("Story bulunamadı"));
        
        // Sadece story sahibi mesajları görebilir
        if (!story.getUser().getId().equals(userId)) {
            throw new RuntimeException("Bu story'nin mesajlarını görme yetkiniz yok");
        }
        
        return messageRepository.findByStoryId(storyId);
    }
}

