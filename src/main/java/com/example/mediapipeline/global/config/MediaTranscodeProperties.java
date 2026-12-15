package com.example.mediapipeline.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "media.transcode")
public record MediaTranscodeProperties(
        String ffmpegPath,
        String ffprobePath,
        String audioBitrate,
        long timeoutSeconds
) {
    public MediaTranscodeProperties {
        if (ffmpegPath == null || ffmpegPath.isBlank()) ffmpegPath = "ffmpeg";
        if (ffprobePath == null || ffprobePath.isBlank()) ffprobePath = "ffprobe";
        if (audioBitrate == null || audioBitrate.isBlank()) audioBitrate = "192k";
        if (timeoutSeconds <= 0) timeoutSeconds = 120;
    }
}