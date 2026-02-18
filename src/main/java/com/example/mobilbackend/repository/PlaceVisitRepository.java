package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.PlaceVisit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlaceVisitRepository extends JpaRepository<PlaceVisit, Long> {
    
    /**
     * Kullanıcının ziyaret ettiği mekanları getirir
     */
    List<PlaceVisit> findByUserIdOrderByVisitedAtDesc(Long userId);
    
    /**
     * Kullanıcının ziyaret ettiği mekanları sayfalama ile getirir
     */
    Page<PlaceVisit> findByUserId(Long userId, Pageable pageable);
    
    /**
     * Kullanıcının belirli bir mekanı ziyaret edip etmediğini kontrol eder
     */
    Optional<PlaceVisit> findFirstByUserIdAndPlaceExternalIdOrderByVisitedAtDesc(
            Long userId, String placeExternalId);
    
    /**
     * Kullanıcının son N gün içinde ziyaret ettiği mekanların external ID'lerini getirir
     */
    @Query(value = """
        SELECT DISTINCT place_external_id 
        FROM place_visits
        WHERE user_id = :userId 
        AND visited_at >= NOW() - (CAST(:days AS TEXT) || ' days')::INTERVAL
        """, nativeQuery = true)
    List<String> findRecentVisitedPlaceIdsByUserId(@Param("userId") Long userId, @Param("days") Integer days);
    
    /**
     * Kullanıcının en çok ziyaret ettiği mekanları getirir
     */
    @Query(value = """
        SELECT pv.* 
        FROM place_visits pv
        WHERE pv.user_id = :userId
        GROUP BY pv.place_external_id, pv.id
        ORDER BY COUNT(*) DESC, MAX(pv.visited_at) DESC
        LIMIT :limit
        """, nativeQuery = true)
    List<PlaceVisit> findMostVisitedPlaces(@Param("userId") Long userId, @Param("limit") Integer limit);
}

