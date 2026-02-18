package com.example.mobilbackend.repository;

import com.example.mobilbackend.entity.PlaceTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlaceTagRepository extends JpaRepository<PlaceTag, Integer> {
    Optional<PlaceTag> findByTag(String tag);
}

