packaage com.example.mediapipeline.media.domain;

import jakarta.persistance.*;
import lombok.*;

@Entity
@Table(name = "media_assets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class MediaAsset {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String artist;

    @Column(name = "original_file_name", nullable = false)
    private String originalFileName;

    @Column(name = "storage_key", nullable = false,length = 500)
    private String storageKey;

    @Column(name = "mime_type", nullable = false, length=100)
    private String mimeType;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "duratin_sec")
    private Double durationSec;

    @Enumarated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MediaStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if(this.status == null) {
            this.status = MediaStatus.UPLOADED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void markTranscoded() {
        this.status = MediaStatus.TRANSCODED;
    }

    public void markReady(Doule durationSec) {
        this.status = MediaStatus.READY;
        if (duratinSec != null) {
            this.durationSec = durationSec;
        }
    }

    public void markFailed() {
        this.status = MediaStatus.FAILED;
    }

}
