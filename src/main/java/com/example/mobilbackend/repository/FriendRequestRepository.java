package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.FriendRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendRequestRepository extends JpaRepository<FriendRequest, Long> {
    
    @Query("SELECT fr FROM FriendRequest fr LEFT JOIN FETCH fr.sender LEFT JOIN FETCH fr.receiver WHERE fr.receiver.id = :receiverId AND fr.status = :status")
    List<FriendRequest> findByReceiverIdAndStatus(@Param("receiverId") Long receiverId, @Param("status") String status);
    
    @Query("SELECT fr FROM FriendRequest fr LEFT JOIN FETCH fr.sender LEFT JOIN FETCH fr.receiver WHERE fr.sender.id = :senderId AND fr.status = :status")
    List<FriendRequest> findBySenderIdAndStatus(@Param("senderId") Long senderId, @Param("status") String status);
    
    @Query("SELECT fr FROM FriendRequest fr LEFT JOIN FETCH fr.sender LEFT JOIN FETCH fr.receiver WHERE fr.sender.id = :senderId AND fr.receiver.id = :receiverId")
    Optional<FriendRequest> findBySenderIdAndReceiverId(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId);
    
    @Query("SELECT fr FROM FriendRequest fr LEFT JOIN FETCH fr.sender LEFT JOIN FETCH fr.receiver WHERE (fr.sender.id = :userId OR fr.receiver.id = :userId) AND fr.status = 'PENDING'")
    List<FriendRequest> findPendingRequestsByUserId(@Param("userId") Long userId);
    
    @Query("SELECT COUNT(fr) > 0 FROM FriendRequest fr WHERE fr.sender.id = :senderId AND fr.receiver.id = :receiverId AND fr.status = :status")
    boolean existsBySenderIdAndReceiverIdAndStatus(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId, @Param("status") String status);
}

