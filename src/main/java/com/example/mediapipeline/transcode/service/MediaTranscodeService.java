package com.example.mediapipeline.transcode.service;

import com.example.mediapipeline.global.config.MediaStorageProperties;
import com.example.mediapipeline.global.config.MediaTranscodeProperties;
import com.example.mediapipeline.media.domain.MediaAsset;
import com.example.mediapipeline.media.repository.MediaAssetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaTranscodeService {

    private final MediaAssetRepository mediaAssetRepository;
    private final MediaStorageProperties storageProperties;
    private final MediaTranscodeProperties transcodeProperties;

    @Transactional
    public void process(Long assetId) {
        MediaAsset asset = mediaAssetRepository.findById(assetId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 미디어 자산입니다. id=" + assetId));
        Path transcodedFile = null;

        try {
            asset.markTranscoding();
            mediaAssetRepository.saveAndFlush(asset);

            Path originalFile = Paths.get(storageProperties.originalDir())
                    .toAbsolutePath()
                    .normalize()
                    .resolve(asset.getStorageKey());
            
            if (!Files.exists(originalFile) || !Files.isRegularFile(originalFile)) {
                throw new IllegalStateException("원본 미디어 파일이 존재하지 않습니다: " + originalFile);
            }

            Path transcodedDir = Paths.get(storageProperties.transcodedDir())
                    .toAbsolutePath()
                    .normalize();
            Files.createDirectories(transcodedDir);

            transcodedFile = transcodedDir.resolve(asset.getStorageKey());

            // 1. ffprobe로 재생 시간(초) 추출
            Double durationSec = extractDurationSeconds(originalFile);

            // 2. ffmpeg로 표준 비트레이트 오디오 트랜스코딩
            transcodeToStandardMp3(originalFile, transcodedFile);

           if (!Files.exists(transcodedFile) || Files.size(transcodedFile) == 0) {
                throw new IllegalStateException("트랜스코딩 결과 파일이 비어 있습니다: " + transcodedFile);
            }

            asset.markReady(durationSec);
            log.info("트랜스코딩 완료: assetId={}, status={}, durationSec={}",
                    asset.getId(), asset.getStatus(), asset.getDurationSec());

        } catch (Exception e) {
            cleanupQuietly(transcodedFile);
            asset.markFailed();
            log.error("트랜스코딩 실패: assetId={}", assetId, e);
        }
    }
    private Double extractDurationSeconds(Path inputFile) throws IOException, InterruptedException {
        List<String> command = List.of(
                transcodeProperties.ffprobePath(),
                "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                inputFile.toString()
        );

        ProcessResult result = runProcess(command);
        if (result.exitCode() != 0) {
            throw new IllegalStateException("ffprobe 실행 실패 (exitCode=" + result.exitCode() + "): " + result.output());
        }

        String raw = result.output().trim();
        if (raw.isEmpty() || "N/A".equalsIgnoreCase(raw)) {
            throw new IllegalStateException("유효한 미디어 재생 시간을 추출할 수 없습니다.");
        }

        try {
            double parsed = Double.parseDouble(raw);
            return Math.round(parsed * 100.0) / 100.0; // 소수점 둘째 자리 반올림
        } catch (NumberFormatException e) {
            throw new IllegalStateException("재생 시간 파싱 실패: raw=" + raw, e);
        }
    }

    private void transcodeToStandardMp3(Path inputFile, Path outputFile) throws IOException, InterruptedException {
        List<String> command = List.of(
                transcodeProperties.ffmpegPath(),
                "-y",
                "-i", inputFile.toString(),
                "-vn",
                "-ar", "44100",
                "-ac", "2",
                "-b:a", transcodeProperties.audioBitrate(),
                "-f", "mp3",
                outputFile.toString()
        );

        ProcessResult result = runProcess(command);
        if (result.exitCode() != 0) {
            throw new IllegalStateException("ffmpeg 변환 실패 (exitCode=" + result.exitCode() + "): " + result.output());
        }
    }

    private ProcessResult runProcess(List<String> command) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        String output;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            output = reader.lines().collect(Collectors.joining("\n"));
        }

        boolean finished = process.waitFor(transcodeProperties.timeoutSeconds(), TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("외부 프로세스 타임아웃 (" + transcodeProperties.timeoutSeconds() + "초 초과)");
        }

        return new ProcessResult(process.exitValue(), output);
    }

    private void cleanupQuietly(Path file) {
        if (file == null) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            log.warn("실패한 트랜스코딩 파일 정리 실패: {}", file, ex);
        }
    }

    private record ProcessResult(int exitCode, String output) {}   
}