# project-pipe

Java 21, Spring Boot 3.4.1, RabbitMQ, FFmpeg/FFprobe를 활용한 비동기 미디어 트랜스코딩 및 스트리밍 백엔드 파이프라인입니다.

## 주요 기능

- **미디어 업로드 및 비동기 처리:** 멀티파트 업로드 후 RabbitMQ 워커가 트랜스코딩을 수행하고 재생 길이(`durationSec`) 및 상태(`UPLOADED` → `TRANSCODING` → `READY` / `FAILED`)를 갱신합니다.
- **조회 및 필터링:** 자산 단건 조회 및 상태별 목록 조회를 지원합니다.
- **구간 스트리밍:** `Range` 헤더를 지원하는 스트리밍 엔드포인트(`206 Partial Content`)를 제공합니다.
- **파일 다운로드:** 변환 완료(`READY`) 자산에 대해 파일명 정제 및 `Content-Disposition: attachment` 헤더를 적용해 다운로드합니다.
- **자산 삭제 및 파일 동기화:** 경로 정규화로 경로 순회를 방지한 뒤 DB 메타데이터 삭제와 원본/변환 파일 정리를 수행합니다.

## 기술 스택

- **Backend:** Java 21, Spring Boot 3.4.1, Spring Web, Spring AMQP (RabbitMQ), Spring Data JPA
- **Database & Broker:** MySQL 8.0, RabbitMQ
- **Media Processing:** FFmpeg, FFprobe

## 아키텍처 흐름

1. `POST /api/media/upload` → 원본 저장, DB 메타데이터 생성(`UPLOADED`), 트랜스코딩 메시지 발행
2. `MediaTranscodeListener` / `MediaTranscodeService` → `ffprobe` 메타데이터 추출 및 `ffmpeg` 변환, 상태 갱신(`READY` / `FAILED`)
3. `GET /api/media/{id}/stream` → `READY` 검증 후 `ResourceRegion` 기반 스트리밍
4. `GET /api/media/{id}/download` → 변환 파일 첨부 다운로드
5. `DELETE /api/media/{id}` → DB 레코드 삭제 및 원본/변환 파일 정리

## API 명세

| 메서드 | 경로 | 설명 | 주요 응답 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/media/upload` | 미디어 업로드 및 트랜스코딩 요청 | `201` |
| `GET` | `/api/media` | 미디어 목록 조회 (`status` 필터 선택) | `200` |
| `GET` | `/api/media/{id}` | 미디어 단건 조회 | `200`, `404` |
| `GET` | `/api/media/{id}/stream` | 구간 스트리밍 (`Range` 지원) | `200`, `206`, `404`, `409` |
| `GET` | `/api/media/{id}/download` | 변환 파일 다운로드 | `200`, `404`, `409` |
| `DELETE` | `/api/media/{id}` | 자산 및 스토리지 파일 삭제 | `204`, `404` |

## 사전 요구사항 및 실행

- JDK 21, MySQL 8.0, RabbitMQ 실행 중
- `ffmpeg`, `ffprobe` 설치 및 시스템 `PATH` 등록 (Windows에서 `CreateProcess error=2`가 발생하면 `PATH` 및 터미널/IDE 재시작 여부 확인)

```bash
./gradlew bootRun

## Docker Compose로 실행

```bash
docker compose up -d
