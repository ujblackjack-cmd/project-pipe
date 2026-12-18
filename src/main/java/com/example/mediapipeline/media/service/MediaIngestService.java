package com.example.mediapipeline.media.service;

import com.example.mediapipeline.global.config.MediaStorageProperties;
import com.example.mediapipeline.global.config.RabbitMqConfig;
import com.example.mediapipeline.media.domain.MediaAsset;
import com.example.mediapipeline.media.domain.MediaStatus;
import com.example.mediapipeline.media.dto.MediaAssetResponse;
import com.example.mediapipeline.media.event.MediaTranscodeRequestedEvent;
import com.example.mediapipeline.media.repository.MediaAssetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MediaIngestService {

    private final MediaAssetRepository mediaAssetRepository;
    private final MediaStorageProperties storageProperties;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public MediaAssetResponse ingest(String title, String artist, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("업로드할 미디어 파일이 비어 있습니다.");
        }

        if (title == null || title.isBlank() || artist == null || artist.isBlank()) {
        throw new IllegalArgumentException("제목과 아티스트명은 필수입니다.");
        }

        if (file == null || file.isEmpty()) {
        throw new IllegalArgumentException("업로드할 미디어 파일이 비어 있습니다.");
        }
        
        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown"
        );
        String extension = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex > -1) {
            extension = originalFilename.substring(dotIndex);
        }

        String storedFilename = UUID.randomUUID() + extension;
        Path targetDir = Paths.get(storageProperties.originalDir()).toAbsolutePath().normalize();
        Path targetFile = targetDir.resolve(storedFilename);
        try {
            Files.createDirectories(targetDir);
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("원본 미디어 파일 저장에 실패했습니다.", e);
        }

        String mimeType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        MediaAsset asset = MediaAsset.builder()
                .title(title.trim())
                .artist(artist.trim())
                .originalFilename(originalFilename)
                .storageKey(storedFilename)
                .mimeType(mimeType)
                .fileSizeBytes(file.getSize())
                .status(MediaStatus.UPLOADED)
                .build();

        MediaAsset saved = mediaAssetRepository.save(asset);
        publishTranscodeRequestedAfterCommit(saved.getId(), saved.getStorageKey());
        
        return MediaAssetResponse.from(saved);
    }

    private void publishTranscodeRequestedAfterCommit(Long assetId, String storageKey) {
        MediaTranscodeRequestedEvent event = new MediaTranscodeRequestedEvent(assetId, storageKey);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    rabbitTemplate.convertAndSend(
                            RabbitMqConfig.MEDIA_EXCHANGE,
                            RabbitMqConfig.TRANSCODE_ROUTING_KEY,
                            event
                    );
                }
            });
        } else {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.MEDIA_EXCHANGE,
                    RabbitMqConfig.TRANSCODE_ROUTING_KEY,
                    event
            );
        }
    }
    
    public List<MediaAssetResponse> getAssets(MediaStatus status) {
        List<MediaAsset> assets = (status != null)
                ? mediaAssetRepository.findAllByStatusOrderByCreatedAtDesc(status)
                : mediaAssetRepository.findAllByOrderByCreatedAtDesc();

        return assets.stream()
                .map(MediaAssetResponse::from)
                .toList();
    }

    public MediaAssetResponse getAsset(Long id) {
        MediaAsset asset = mediaAssetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 미디어 자산입니다. id=" + id));
        return MediaAssetResponse.from(asset);
    }
}