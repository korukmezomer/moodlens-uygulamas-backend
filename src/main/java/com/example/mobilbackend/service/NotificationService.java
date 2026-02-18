package com.example.mobilbackend.service;

import com.example.mobilbackend.entity.Notification;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.NotificationRepository;
import com.example.mobilbackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    
    @Transactional
    public Notification createNotification(Long userId, String type, String title, String message, Long relatedUserId, Long relatedEntityId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı"));
        
        User relatedUser = null;
        if (relatedUserId != null) {
            relatedUser = userRepository.findById(relatedUserId).orElse(null);
        }
        
        Notification notification = Notification.builder()
            .user(user)
            .type(type)
            .title(title)
            .message(message)
            .relatedUser(relatedUser)
            .relatedEntityId(relatedEntityId)
            .isRead(false)
            .createdAt(LocalDateTime.now())
            .build();
        
        return notificationRepository.save(notification);
    }
    
    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
    
    public List<Notification> getUnreadNotifications(Long userId) {
        return notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
    }
    
    public Long getUnreadCount(Long userId) {
        return notificationRepository.countUnreadByUserId(userId);
    }
    
    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new RuntimeException("Bildirim bulunamadı"));
        
        if (!notification.getUser().getId().equals(userId)) {
            throw new RuntimeException("Bu bildirim size ait değil");
        }
        
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }
    
    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unreadNotifications = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
        unreadNotifications.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(unreadNotifications);
    }
    
    @Transactional
    public void deleteNotification(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new RuntimeException("Bildirim bulunamadı"));
        
        if (!notification.getUser().getId().equals(userId)) {
            throw new RuntimeException("Bu bildirim size ait değil");
        }
        
        notificationRepository.delete(notification);
    }
}

