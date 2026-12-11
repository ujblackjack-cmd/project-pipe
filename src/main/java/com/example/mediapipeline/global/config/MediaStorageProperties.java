package com.example.mediapipeline.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "media.storage")
public record MediaStorageProperties(
        String originalDir,
        String transcodedDir
) {
}