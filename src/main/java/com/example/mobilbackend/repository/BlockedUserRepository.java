package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.BlockedUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BlockedUserRepository extends JpaRepository<BlockedUser, Long> {
    
    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
    
    Optional<BlockedUser> findByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
    
    void deleteByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
}

