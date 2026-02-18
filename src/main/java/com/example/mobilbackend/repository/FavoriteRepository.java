package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    
    /**
     * Kullanıcının favorilerini getirir
     */
    List<Favorite> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    /**
     * Kullanıcının belirli bir mekanı favorilerinde olup olmadığını kontrol eder
     */
    Optional<Favorite> findByUserIdAndPlaceExternalId(Long userId, String placeExternalId);
    
    /**
     * Kullanıcının favorilerinden bir mekanı siler
     */
    void deleteByUserIdAndPlaceExternalId(Long userId, String placeExternalId);
    
    /**
     * Kullanıcının favori sayısını getirir
     */
    @Query("SELECT COUNT(f) FROM Favorite f WHERE f.user.id = :userId")
    Long countByUserId(@Param("userId") Long userId);
    
    /**
     * Tüm favorileri user ile birlikte getirir (Admin için)
     */
    @Query("SELECT f FROM Favorite f LEFT JOIN FETCH f.user ORDER BY f.createdAt DESC")
    List<Favorite> findAllWithUser();
}

