package com.example.mediapipeline.media.event;

public record MediaTranscodeRequestedEvent(
    Long assetId,
    String storageKey
) {
}
