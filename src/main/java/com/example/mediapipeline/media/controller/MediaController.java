package com.example.mediapipeline.media.controller;

import com.example.mediapipeline.media.domain.MediaStatus;
import com.example.mediapipeline.media.dto.MediaAssetResponse;
import com.example.mediapipeline.media.service.MediaIngestService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
@Validated
public class MediaController {

    private final MediaIngestService mediaIngestService;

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
}