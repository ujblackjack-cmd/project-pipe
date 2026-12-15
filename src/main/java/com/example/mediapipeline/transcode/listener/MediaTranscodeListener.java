package com.example.mediapipeline.transcode.listener;

import com.example.mediapipeline.global.config.RabbitMqConfig;
import com.example.mediapipeline.media.event.MediaTranscodeRequestedEvent;
import com.example.mediapipeline.transcode.service.MediaTranscodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MediaTranscodeListener {

    private final MediaTranscodeService mediaTranscodeService;

    @RabbitListener(queues = RabbitMqConfig.TRANSCODE_QUEUE)
    public void onTranscodeRequested(MediaTranscodeRequestedEvent event) {
        log.info("트랜스코딩 요청 수신: assetId={}, storageKey={}", event.assetId(), event.storageKey());
        mediaTranscodeService.process(event.assetId());
    }
}