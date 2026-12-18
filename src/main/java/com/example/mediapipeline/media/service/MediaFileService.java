package com.example.mediapipeline.media.service;

import com.example.mediapipeline.media.domain.MediaAsset;
import com.example.mediapipeline.media.domain.MediaStatus;
import com.example.mediapipeline.media.repository.MediaAssetRepository;
import com.example.mediapipeline.global.config.MediaStorageProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaFileService {

    private final MediaAssetRepository mediaAssetRepository;
    private final MediaStorageProperties storageProperties;

    @Transactional(readOnly = true)
    public ResolvedMediaFile resolveTranscodedFile(Long id) {
        MediaAsset asset = findAssetOrThrow(id);
        if (asset.getStatus() != MediaStatus.READY) {
            throw new IllegalStateException("트랜스코딩이 완료되지 않은 자산입니다. 현재 상태: " + asset.getStatus());
        }

        Path baseDir = Path.of(storageProperties.transcodedDir()).toAbsolutePath().normalize();
        Path filePath = resolveSafePath(baseDir, asset.getStorageKey());

        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IllegalArgumentException("존재하지 않는 변환 미디어 파일입니다. id=" + id);
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            String contentType = probeContentType(filePath);
            return new ResolvedMediaFile(asset, filePath, resource, contentType);
        } catch (MalformedURLException e) {
            throw new IllegalStateException("미디어 리소스 경로를 읽을 수 없습니다.", e);
        }
    }

    @Transactional
    public void delete(Long id) {
        MediaAsset asset = findAssetOrThrow(id);
        String storageKey = asset.getStorageKey();

        // 1. DB 레코드 먼저 삭제 (동시 요청/재시도 정합성 확보)
        mediaAssetRepository.delete(asset);

        // 2. 원본/변환 파일 정리 (없어도 실패로 간주하지 않음)
        deleteIfExists(Path.of(storageProperties.originalDir()), storageKey, id, "원본");
        deleteIfExists(Path.of(storageProperties.transcodedDir()), storageKey, id, "변환");
    }

    private MediaAsset findAssetOrThrow(Long id) {
        return mediaAssetRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 미디어 자산입니다. id=" + id));
    }

    private Path resolveSafePath(Path baseDir, String filename) {
        Path resolved = baseDir.resolve(filename).normalize();
        if (!resolved.startsWith(baseDir)) {
            throw new IllegalArgumentException("잘못된 스토리지 경로입니다.");
        }
        return resolved;
    }

    private String probeContentType(Path filePath) {
        try {
            String detected = Files.probeContentType(filePath);
            return detected != null ? detected : "audio/mpeg";
        } catch (IOException e) {
            return "audio/mpeg";
        }
    }

    private void deleteIfExists(Path dir, String filename, Long id, String label) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        Path baseDir = dir.toAbsolutePath().normalize();
        Path target = resolveSafePath(baseDir, filename);
        try {
            boolean deleted = Files.deleteIfExists(target);
            if (deleted) {
                log.info("{} 파일 삭제 완료: assetId={}, path={}", label, id, target);
            }
        } catch (IOException e) {
            log.warn("{} 파일 삭제 실패(수동 점검 필요): assetId={}, path={}", label, id, target, e);
        }
    }

    public record ResolvedMediaFile(
            MediaAsset asset,
            Path path,
            Resource resource,
            String contentType
    ) {}
}