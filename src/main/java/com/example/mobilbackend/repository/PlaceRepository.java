package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.Place;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlaceRepository extends JpaRepository<Place, Long> {
    Optional<Place> findByExternalId(String externalId);
    
    @Query(value = """
        SELECT p.*, 
               (6371000 * acos(
                   cos(radians(:lat)) * cos(radians(p.latitude)) * 
                   cos(radians(p.longitude) - radians(:lon)) + 
                   sin(radians(:lat)) * sin(radians(p.latitude))
               )) AS distance
        FROM places p
        WHERE (6371000 * acos(
                   cos(radians(:lat)) * cos(radians(p.latitude)) * 
                   cos(radians(p.longitude) - radians(:lon)) + 
                   sin(radians(:lat)) * sin(radians(p.latitude))
               )) <= :radius
        ORDER BY distance ASC
        LIMIT :limit
        """, nativeQuery = true)
    List<Place> findNearbyPlaces(@Param("lat") Double latitude, 
                                  @Param("lon") Double longitude, 
                                  @Param("radius") Integer radius,
                                  @Param("limit") Integer limit);
    
    @Query(value = """
        SELECT p.*, 
               (6371000 * acos(
                   cos(radians(:lat)) * cos(radians(p.latitude)) * 
                   cos(radians(p.longitude) - radians(:lon)) + 
                   sin(radians(:lat)) * sin(radians(p.latitude))
               )) AS distance
        FROM places p
        WHERE (6371000 * acos(
                   cos(radians(:lat)) * cos(radians(p.latitude)) * 
                   cos(radians(p.longitude) - radians(:lon)) + 
                   sin(radians(:lat)) * sin(radians(p.latitude))
               )) <= :radius
        AND EXISTS (
            SELECT 1 FROM unnest(p.tags) AS tag
            WHERE tag = ANY(:tags)
        )
        ORDER BY distance ASC
        LIMIT :limit
        """, nativeQuery = true)
    List<Place> findNearbyPlacesByTags(@Param("lat") Double latitude, 
                                       @Param("lon") Double longitude, 
                                       @Param("radius") Integer radius,
                                       @Param("tags") String[] tags,
                                       @Param("limit") Integer limit);
    
    List<Place> findByIsEditorChoiceTrue();
}

