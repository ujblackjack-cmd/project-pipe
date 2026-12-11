package com.example.mediapipeline.media.repository;

import com.example.mediapipeline.media.domain.MediaAsset;
import com.example.mediapipeline.media.domain.MediaStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {
    List<MediaAsset> findAllByStatusOrderByCreatedAtDesc(MediaStatus status);
    List<MediaAsset> findAllByOrderByCreatedAtDesc();
}