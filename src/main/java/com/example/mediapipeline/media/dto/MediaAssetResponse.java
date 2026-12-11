package com.example.mediapipeline.media.dto;

import com.example.mediapipeline.media.domain.MediaAsset;
import com.example.mediapipeline.media.domain.MediaStatus;

import java.time.LocalDateTime;

public record MediaAssetResponse(
        Long id,
        String title,
        String artist,
        String originalFilename,
        String mimeType,
        Long fileSizeBytes,
        Double durationSec,
        MediaStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static MediaAssetResponse from(MediaAsset asset) {
        return new MediaAssetResponse(
                asset.getId(),
                asset.getTitle(),
                asset.getArtist(),
                asset.getOriginalFilename(),
                asset.getMimeType(),
                asset.getFileSizeBytes(),
                asset.getDurationSec(),
                asset.getStatus(),
                asset.getCreatedAt(),
                asset.getUpdatedAt()
        );
    }
}