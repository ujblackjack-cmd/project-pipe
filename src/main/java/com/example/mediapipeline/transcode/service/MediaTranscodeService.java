package com.example.mediapipeline.transcode.service;

import com.example.mediapipeline.global.config.MediaStorageProperties;
import com.example.mediapipeline.media.domain.MediaAsset;
import com.example.mediapipeline.media.repository.MediaAssetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaTranscodeService {

    private final MediaAssetRepository mediaAssetRepository;
    private final MediaStorageProperties storageProperties;

    @Transactional
    public void process(Long assetId) {
        MediaAsset asset = mediaAssetRepository.findById(assetId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 미디어 자산입니다. id=" + assetId));

        try {
            asset.markTranscoding();
            mediaAssetRepository.saveAndFlush(asset);

            Path originalFile = Paths.get(storageProperties.originalDir())
                    .toAbsolutePath()
                    .normalize()
                    .resolve(asset.getStorageKey());

            Path transcodedDir = Paths.get(storageProperties.transcodedDir())
                    .toAbsolutePath()
                    .normalize();

            Files.createDirectories(transcodedDir);
            Path transcodedFile = transcodedDir.resolve(asset.getStorageKey());

            // 1차 파이프라인 검증용 파일 출력 (추후 ffmpeg 변환 명령으로 교체 가능)
            Files.copy(originalFile, transcodedFile, StandardCopyOption.REPLACE_EXISTING);

            asset.markReady(null);
            log.info("트랜스코딩 완료: assetId={}, status={}", asset.getId(), asset.getStatus());
        } catch (Exception e) {
            asset.markFailed();
            log.error("트랜스코딩 실패: assetId={}", assetId, e);
        }
    }
}