package com.example.media.repository;

import com.example.media.domain.MediaAsset;
import com.example.media.domain.MediaStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long>{
    List<MediaAsset> findAllByStatusOrderByCreatedDesc(MediaStatus status);
    List<MediaAsset> findALlByOrderByCreatedDesc(List<MediaStatus> statuses);
}
