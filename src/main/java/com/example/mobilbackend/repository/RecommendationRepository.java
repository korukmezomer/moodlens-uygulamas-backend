package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {
    List<Recommendation> findByUserIdOrderByScoreDesc(Long userId);
    
    @Query("SELECT r FROM Recommendation r WHERE r.user.id = :userId AND r.emotionLog.id = :emotionLogId ORDER BY r.score DESC")
    List<Recommendation> findByUserIdAndEmotionLogId(@Param("userId") Long userId, 
                                                      @Param("emotionLogId") Long emotionLogId);
    
    @Query("SELECT r FROM Recommendation r WHERE r.user.id = :userId ORDER BY r.emotionLog.createdAt DESC, r.score DESC")
    List<Recommendation> findRecentByUserId(@Param("userId") Long userId, org.springframework.data.domain.Pageable pageable);
    
    /**
     * Kullanıcının son N gün içinde gördüğü mekan ID'lerini getirir
     */
    @Query(value = """
        SELECT DISTINCT r.place_id 
        FROM recommendations r
        JOIN emotion_logs el ON r.emotion_log_id = el.id
        WHERE r.user_id = :userId 
        AND el.created_at >= NOW() - (CAST(:days AS TEXT) || ' days')::INTERVAL
        """, nativeQuery = true)
    List<Long> findRecentPlaceIdsByUserId(@Param("userId") Long userId, @Param("days") Integer days);
    
    @Query("SELECT r FROM Recommendation r LEFT JOIN FETCH r.user LEFT JOIN FETCH r.place LEFT JOIN FETCH r.emotionLog ORDER BY r.createdAt DESC")
    List<Recommendation> findAllWithUserAndPlace();
}

