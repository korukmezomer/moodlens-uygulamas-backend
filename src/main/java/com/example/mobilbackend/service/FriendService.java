package com.example.mobilbackend.service;

import com.example.mobilbackend.entity.Friend;
import com.example.mobilbackend.entity.FriendRequest;
import com.example.mobilbackend.entity.User;
import com.example.mobilbackend.repository.FriendRepository;
import com.example.mobilbackend.repository.FriendRequestRepository;
import com.example.mobilbackend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FriendService {
    
    private final FriendRepository friendRepository;
    private final FriendRequestRepository friendRequestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    
    @Transactional
    public FriendRequest sendFriendRequest(Long senderId, Long receiverId) {
        if (senderId.equals(receiverId)) {
            throw new RuntimeException("Kendi kendinize arkadaşlık isteği gönderemezsiniz");
        }
        
        User sender = userRepository.findById(senderId)
            .orElseThrow(() -> new RuntimeException("Gönderen kullanıcı bulunamadı"));
        
        User receiver = userRepository.findById(receiverId)
            .orElseThrow(() -> new RuntimeException("Alıcı kullanıcı bulunamadı"));
        
        // Zaten arkadaş mı kontrol et
        if (friendRepository.areFriends(senderId, receiverId)) {
            throw new RuntimeException("Bu kullanıcı zaten arkadaşınız");
        }
        
        // Bekleyen istek var mı kontrol et
        if (friendRequestRepository.existsBySenderIdAndReceiverIdAndStatus(senderId, receiverId, "PENDING")) {
            throw new RuntimeException("Bu kullanıcıya zaten arkadaşlık isteği gönderdiniz");
        }
        
        // Ters istek var mı kontrol et (receiverId gönderen, senderId alan olarak)
        Optional<FriendRequest> reverseRequest = friendRequestRepository.findBySenderIdAndReceiverId(receiverId, senderId);
        if (reverseRequest.isPresent() && "PENDING".equals(reverseRequest.get().getStatus())) {
            // Ters isteği kabul et
            // reverseRequest'te: receiverId gönderen, senderId alan
            // acceptFriendRequest'te: ilk parametre alan, ikinci parametre gönderen
            // O yüzden: acceptFriendRequest(senderId, receiverId) - senderId alan, receiverId gönderen
            FriendRequest request = reverseRequest.get();
            request.setStatus("ACCEPTED");
            friendRequestRepository.save(request);
            
            // Arkadaşlık oluştur
            Friend friendship = Friend.builder()
                .user(request.getSender())  // receiverId
                .friend(request.getReceiver())  // senderId
                .build();
            
            friendRepository.save(friendship);
            
            // Bildirim oluştur (gönderen için - yani receiverId için)
            try {
                notificationService.createNotification(
                    receiverId,
                    "FRIEND_ACCEPTED",
                    "Arkadaşlık İsteği Kabul Edildi",
                    sender.getUsername() + " arkadaşlık isteğinizi kabul etti",
                    senderId,
                    request.getId()
                );
            } catch (Exception e) {
                log.error("Bildirim oluşturulurken hata: {}", e.getMessage());
            }
            
            log.info("Arkadaşlık oluşturuldu (ters istek): {} ve {}", request.getSender().getUsername(), request.getReceiver().getUsername());
            return request;
        }
        
        FriendRequest request = FriendRequest.builder()
            .sender(sender)
            .receiver(receiver)
            .status("PENDING")
            .build();
        
        request = friendRequestRepository.save(request);
        
        // Bildirim oluştur
        try {
            notificationService.createNotification(
                receiverId,
                "FRIEND_REQUEST",
                "Yeni Arkadaşlık İsteği",
                sender.getUsername() + " size arkadaşlık isteği gönderdi",
                senderId,
                request.getId()
            );
        } catch (Exception e) {
            log.error("Bildirim oluşturulurken hata: {}", e.getMessage());
        }
        
        return request;
    }
    
    @Transactional
    public FriendRequest acceptFriendRequest(Long receiverId, Long senderId) {
        FriendRequest request = friendRequestRepository
            .findBySenderIdAndReceiverId(senderId, receiverId)
            .orElseThrow(() -> new RuntimeException("Arkadaşlık isteği bulunamadı"));
        
        if (!"PENDING".equals(request.getStatus())) {
            throw new RuntimeException("Bu istek zaten işlenmiş");
        }
        
        request.setStatus("ACCEPTED");
        friendRequestRepository.save(request);
        
        // Arkadaşlık oluştur (tek kayıt yeterli - sorgularken çift yönlü kontrol ediyoruz)
        Friend friendship = Friend.builder()
            .user(request.getSender())
            .friend(request.getReceiver())
            .build();
        
        friendRepository.save(friendship);
        
        // Bildirim oluştur (gönderen için)
        try {
            notificationService.createNotification(
                senderId,
                "FRIEND_ACCEPTED",
                "Arkadaşlık İsteği Kabul Edildi",
                request.getReceiver().getUsername() + " arkadaşlık isteğinizi kabul etti",
                receiverId,
                request.getId()
            );
        } catch (Exception e) {
            log.error("Bildirim oluşturulurken hata: {}", e.getMessage());
        }
        
        log.info("Arkadaşlık oluşturuldu: {} ve {}", request.getSender().getUsername(), request.getReceiver().getUsername());
        
        return request;
    }
    
    @Transactional
    public void rejectFriendRequest(Long receiverId, Long senderId) {
        FriendRequest request = friendRequestRepository
            .findBySenderIdAndReceiverId(senderId, receiverId)
            .orElseThrow(() -> new RuntimeException("Arkadaşlık isteği bulunamadı"));
        
        request.setStatus("REJECTED");
        friendRequestRepository.save(request);
    }
    
    public List<User> getFriends(Long userId) {
        List<User> friends1 = friendRepository.findFriendsByUserId(userId);
        List<User> friends2 = friendRepository.findFriendsByFriendId(userId);
        
        // Birleştir ve tekrarları kaldır
        friends1.addAll(friends2);
        return friends1.stream()
            .distinct()
            .collect(Collectors.toList());
    }
    
    public List<FriendRequest> getPendingRequests(Long userId) {
        return friendRequestRepository.findPendingRequestsByUserId(userId);
    }
    
    public List<FriendRequest> getReceivedRequests(Long userId) {
        return friendRequestRepository.findByReceiverIdAndStatus(userId, "PENDING");
    }
    
    @Transactional
    public void removeFriend(Long userId, Long friendId) {
        // Her iki yöndeki arkadaşlığı sil
        friendRepository.findFriendship(userId, friendId).ifPresent(friendRepository::delete);
    }
    
    public boolean areFriends(Long userId, Long friendId) {
        return friendRepository.areFriends(userId, friendId);
    }
}

