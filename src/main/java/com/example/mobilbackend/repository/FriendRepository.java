package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Friend;
import com.example.mobilbackend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendRepository extends JpaRepository<Friend, Long> {
    
    List<Friend> findByUserId(Long userId);
    
    List<Friend> findByFriendId(Long friendId);
    
    @Query("SELECT f FROM Friend f WHERE (f.user.id = :userId AND f.friend.id = :friendId) OR (f.user.id = :friendId AND f.friend.id = :userId)")
    Optional<Friend> findFriendship(@Param("userId") Long userId, @Param("friendId") Long friendId);
    
    @Query("SELECT f.friend FROM Friend f WHERE f.user.id = :userId")
    List<User> findFriendsByUserId(@Param("userId") Long userId);
    
    @Query("SELECT f.user FROM Friend f WHERE f.friend.id = :userId")
    List<User> findFriendsByFriendId(@Param("userId") Long userId);
    
    @Query("SELECT CASE WHEN COUNT(f) > 0 THEN true ELSE false END FROM Friend f WHERE (f.user.id = :userId AND f.friend.id = :friendId) OR (f.user.id = :friendId AND f.friend.id = :userId)")
    boolean areFriends(@Param("userId") Long userId, @Param("friendId") Long friendId);
    
    @Query("SELECT COUNT(DISTINCT CASE WHEN f.user.id = :userId THEN f.friend.id ELSE f.user.id END) FROM Friend f WHERE f.user.id = :userId OR f.friend.id = :userId")
    Long countFriendsByUserId(@Param("userId") Long userId);
    
    void deleteByUserIdAndFriendId(Long userId, Long friendId);
}

