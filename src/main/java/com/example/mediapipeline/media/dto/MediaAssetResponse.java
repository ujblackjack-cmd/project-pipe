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
    public static MediaAssetResponse from(MediaAsset mediaAsset) {
        return new MediaAssetResponse(
                mediaAsset.getId(),
                mediaAsset.getTitle(),
                mediaAsset.getArtist(),
                mediaAsset.getOriginalFilename(),
                mediaAsset.getMimeType(),
                mediaAsset.getFileSizeBytes(),
                mediaAsset.getDurationSec(),
                mediaAsset.getStatus(),
                mediaAsset.getCreated()
        );
    }
}
