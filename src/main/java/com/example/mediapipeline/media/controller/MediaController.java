package com.example.mediapipeline.media.controller;

import com.example.mediapipeline.media.domain.MediaStatus;
import com.example.mediapipeline.media.dto.MediaAssetResponse;
import com.example.mediapipeline.media.service.MediaFileService;
import com.example.mediapipeline.media.service.MediaIngestService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;

import org.springframework.core.io.support.ResourceRegion;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
@Validated
public class MediaController {

    private final MediaIngestService mediaIngestService;
    private final MediaFileService mediaFileService;

    private String sanitizeFilename(String filename) {
    if (filename == null || filename.isBlank()) {
        return "media.mp3";
    }
    return filename.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
    }

    private String stripExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return dotIndex > 0 ? filename.substring(0, dotIndex) : filename;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MediaAssetResponse> uploadMedia(
            @RequestParam("title") @NotBlank(message = "제목은 필수입니다.") String title,
            @RequestParam("artist") @NotBlank(message = "아티스트명은 필수입니다.") String artist,
            @RequestPart("file") MultipartFile file
    ) {
        MediaAssetResponse response = mediaIngestService.ingest(title, artist, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<MediaAssetResponse>> getMediaList(
            @RequestParam(value = "status", required = false) MediaStatus status
    ) {
        return ResponseEntity.ok(mediaIngestService.getAssets(status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MediaAssetResponse> getMediaDetail(@PathVariable Long id) {
        return ResponseEntity.ok(mediaIngestService.getAsset(id));
    }
    @GetMapping("/{id}/stream")
    public ResponseEntity<ResourceRegion> stream(
        @PathVariable Long id,
        @RequestHeader HttpHeaders headers
    ) throws IOException {
        MediaFileService.ResolvedMediaFile file = mediaFileService.resolveTranscodedFile(id);
        long contentLength = file.resource().contentLength();

        ResourceRegion region;
        HttpRange range = headers.getRange().stream().findFirst().orElse(null);
        if (range != null) {
            long start = range.getRangeStart(contentLength);
            long end = range.getRangeEnd(contentLength);
            long regionLength = Math.min(1024L * 1024L, end - start + 1); // 최대 1MB 청크
            region = new ResourceRegion(file.resource(), start, regionLength);
        } else {
            long regionLength = Math.min(1024L * 1024L, contentLength);
            region = new ResourceRegion(file.resource(), 0, regionLength);
        }

        return ResponseEntity.status(range != null ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK)
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .body(region);
        }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) throws IOException {
        MediaFileService.ResolvedMediaFile file = mediaFileService.resolveTranscodedFile(id);

        String downloadName = sanitizeFilename(file.asset().getOriginalFilename());
        if (!downloadName.toLowerCase().endsWith(".mp3")) {
            downloadName = stripExtension(downloadName) + ".mp3";
        }

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(downloadName, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(file.resource().contentLength())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file.resource());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        mediaFileService.delete(id);
        return ResponseEntity.noContent().build();
    }
}