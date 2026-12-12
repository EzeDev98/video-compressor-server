<div align="center">
<img src="docs/logo.png" width="96" height="96" alt="Video Compressor logo" />

# Video Compressor — Server

**The Spring Boot backend powering local video compression via FFmpeg, with real-time progress over WebSocket.**

[![Java](https://img.shields.io/badge/Java-21-3498db)](#technology-stack)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.6-3498db)](#technology-stack)
[![Tests](https://img.shields.io/badge/tests-97%20passing-2ecc71)](#testing)
[![License](https://img.shields.io/badge/license-MIT-2c3e50)](#license)

</div>

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Features](#features)
3. [Technology Stack](#technology-stack)
4. [Architecture](#architecture)
5. [Package Structure](#package-structure)
6. [Compression Request Flow](#compression-request-flow)
7. [REST API Reference](#rest-api-reference)
8. [WebSocket — Real-Time Progress](#websocket--real-time-progress)
9. [Compression Profiles](#compression-profiles)
10. [Exception Handling](#exception-handling)
11. [Configuration](#configuration)
12. [Installation](#installation)
13. [Running the Application](#running-the-application)
14. [Testing](#testing)
15. [Build for Production](#build-for-production)
16. [Deployment](#deployment)
17. [Known Limitations & Production Notes](#known-limitations--production-notes)
18. [Future Improvements](#future-improvements)
19. [Contributing](#contributing)
20. [License](#license)
21. [Author](#author)
22. [Acknowledgements](#acknowledgements)

---

## Project Overview

This is the backend service for **Video Compressor** — a local-first video compression tool. It accepts a video upload over REST, compresses it using FFmpeg according to a caller-selected profile, and streams live progress back to the client over WebSocket. The companion React PWA client has its own separate repository and documentation; this document covers the server only.

The backend owns all compression knowledge — the client never sends FFmpeg parameters, only a named profile (`SMALLER_FILE`, `FASTER_UPLOAD`, `KEEP_QUALITY`). This keeps encoding decisions centralized, testable, and free to evolve without any client changes.

## Features

- Multipart video upload with server-side validation (content type, size limit)
- FFmpeg-based compression with three selectable, independently-tuned profiles
- Live compression progress over WebSocket (STOMP/SockJS), parsed from FFmpeg's own progress stream
- Cancellable in-flight compression jobs, with real OS process termination
- Wake-up and readiness endpoints, so the client can handle a cold start on free hosting
- Structured, consistent JSON error responses across every failure mode — no leaked stack traces, no ambiguous generic errors
- Centralized, typed configuration via a single `@ConfigurationProperties` class — no scattered `@Value` fields or magic numbers
- Extensible compression profile system — a new profile requires adding one class, not modifying existing code (Open/Closed Principle)
- 97 automated tests across unit, mocked-collaborator, and `MockMvc` HTTP-layer coverage

## Technology Stack

| Technology | Purpose | Why this over the alternatives |
|---|---|---|
| **Java 21** | Language runtime | Modern language features (records for `CompressionParameters`, pattern-matching `switch`) without needing a preview flag. |
| **Spring Boot 3.4.6** | Application framework | Dependency injection, embedded servlet container, and `@ConfigurationProperties` binding remove enormous amounts of manual wiring compared to a bare servlet app. |
| **Spring WebSocket (STOMP over SockJS)** | Real-time progress | Matches the client's `@stomp/stompjs` + `sockjs-client` setup; a broker-backed pub/sub model is a natural fit for "broadcast progress to whoever's listening," simpler than hand-rolling raw WebSocket message framing. |
| **Maven** | Build tool | Standard for Spring Boot projects; declarative dependency management and a predictable, conventional project layout. |
| **JUnit 5 + Mockito + AssertJ (via `spring-boot-starter-test`)** | Testing | Already bundled with Spring Boot's test starter — no extra dependencies needed for a full unit + mocking + Spring-slice testing toolkit. |
| **JaCoCo** | Coverage reporting | Maven-native, generates an HTML report as a normal side effect of `mvn test` — no separate tool or CI step required to see coverage locally. |
| **Lombok** | Boilerplate reduction | Used on simple DTOs (`@Getter`/`@Setter`/`@NoArgsConstructor`/`@AllArgsConstructor`) to avoid hand-written accessors on plain data classes. |
| **FFmpeg / FFprobe (external binaries)** | Compression engine | The actual video encoding and duration-probing work — invoked directly via `ProcessBuilder`, not through a Java wrapper library, for direct control over the exact command-line flags each compression profile needs. |

## Architecture

```mermaid
flowchart TD
    Client([React PWA client]) --> VC[VideoController]
    Client -.WebSocket.-> WSC[WebSocketController]

    VC --> VSI["VideoServiceImpl (@Async)"]
    VSI --> Exec[VideoCompressionExecutorService]

    Exec --> Validators[validator/<br/>FileValidator, DiskSpaceValidator,<br/>CompressionResultValidator]
    Exec --> Storage[storage/<br/>PathResolver, FileStorageService]
    Exec --> Ffmpeg[compression/ffmpeg/<br/>VideoDurationProbe, FfmpegCommandBuilder,<br/>FfmpegProcessRunner]
    Exec --> Mapper[mapper/ResponseMapper]
    Exec --> JobService[CompressionJobServiceImpl]

    Ffmpeg --> Tracker[CompressionProgressTracker]
    JobService --> WSS[WebSocketServiceImpl]
    Tracker --> WSS
    WSS --> Broker[STOMP broker<br/>/topic/update-progress]

    subgraph CrossCutting[Cross-cutting]
        GEH["GlobalExceptionHandler<br/>@RestControllerAdvice"]
        Props["CompressionProperties<br/>@ConfigurationProperties"]
        Registry["CompressionProfileRegistry<br/>+ profile strategies"]
    end
```

The design follows a layered structure with a strict single-responsibility split: **controllers** only translate HTTP/WebSocket concerns, **`VideoCompressionExecutorService`** orchestrates the compression pipeline without doing any of the work itself, and every individual concern (validation, storage, FFmpeg command construction, process execution, progress tracking, response mapping) lives in its own small, independently-testable class.

## Package Structure

```
src/main/java/com/video/compression/app/
├── config/              # CorsConfig, WebSocketConfig, MultipartConfig, CompressionProperties
├── controller/          # VideoController, ReadyController, WebSocketController
├── service/             # VideoService, CompressionJobService (interfaces)
├── service/impl/        # VideoServiceImpl, CompressionJobServiceImpl, VideoCompressionExecutorService
├── compression/ffmpeg/  # FfmpegCommandBuilder, FfmpegProcessRunner, VideoDurationProbe,
│                        # CompressionProgressTracker, FfmpegTimecodeParser
├── compression/profile/ # CompressionProfileStrategy + SmallerFile/FasterUpload/KeepQuality
│                        # strategies, CompressionProfileRegistry, CompressionParameters
├── storage/             # PathResolver, FileStorageService
├── validator/           # FileValidator, DiskSpaceValidator, CompressionResultValidator
├── mapper/               # ResponseMapper
├── dto/                  # CompressionSuccessResponse, ErrorResponse, JobStatusResponse
├── enums/                # CompressionProfile, ResponseStatus
├── constant/             # CompressionMessages, WebSocketDestinations
├── exception/             # All custom exceptions + GlobalExceptionHandler
└── response/              # CompressionProgress (WebSocket message payload)
```

Every package has exactly one job. No class outside `validator/` performs validation; no class outside `compression/ffmpeg/` builds or runs an FFmpeg command. This structure is a direct result of an SRP-driven refactor from an earlier, more monolithic version of this service — see [Known Limitations & Production Notes](#known-limitations--production-notes) for what's still outstanding.

## Compression Request Flow

```mermaid
flowchart TD
    A["POST /api/v1/video/compress (multipart)"] --> B[FileValidator: type & size check]
    B --> C[PathResolver + DiskSpaceValidator:<br/>prepare output dir, check space]
    C --> D[FileStorageService: save upload to temp file]
    D --> E[VideoDurationProbe: ffprobe total duration]
    E --> F[FfmpegCommandBuilder:<br/>resolve profile → CRF / preset / bitrate]
    F --> G[FfmpegProcessRunner: start ffmpeg process]
    G --> H[CompressionJobService.registerJob:<br/>track for cancellation]
    H --> I[CompressionProgressTracker<br/>background thread reads stdout → WebSocket]
    H --> J["waitFor(timeout) on calling thread"]
    I --> K[CompressionResultValidator:<br/>exit code & output file check]
    J --> K
    K --> L[ResponseMapper → CompressionSuccessResponse]

    B -.throws.-> ERR[Any step can throw a custom<br/>unchecked exception]
    C -.throws.-> ERR
    D -.throws.-> ERR
    E -.throws.-> ERR
    G -.throws.-> ERR
    J -.timeout.-> ERR
    K -.throws.-> ERR
    ERR --> GEH[GlobalExceptionHandler →<br/>mapped HTTP status + ErrorResponse JSON]

    H -.finally.-> CLEANUP[jobService.cleanupJob<br/>fileStorageService.cleanUp<br/>always runs]
```

Cancellation follows a parallel path: `POST /api/v1/video/cancel/{jobId}` looks up the tracked `Process` in `CompressionJobServiceImpl`, calls `destroyForcibly()`, broadcasts a `"Compression cancelled"` progress message over the same WebSocket topic, and returns a `JobStatusResponse`.

## REST API Reference

Base path: `${app.title}` (`/api/v1` by default, per `application.properties`).

### `POST /video/compress`

Multipart form request.

| Field | Type | Required | Description |
|---|---|---|---|
| `file` | file | Yes | The video file to compress |
| `filename` | string | No | Overrides the original filename if provided |
| `jobId` | string | Yes | Client-generated unique ID for this compression job (used for cancellation and progress correlation) |
| `compressionProfile` | string | No | One of `SMALLER_FILE`, `FASTER_UPLOAD`, `KEEP_QUALITY`. Falls back to `compression.default-profile` if omitted |

**Success — `200 OK`**
```json
{
  "status": "COMPLETED",
  "message": "Video compression successful",
  "filePath": "/path/to/compressed_video.mp4",
  "originalFileSize": 15000000,
  "compressedSize": 6200000,
  "percentage": 58.7
}
```

**Failure** — see [Exception Handling](#exception-handling) for the full status/exception mapping.

### `POST /video/cancel/{jobId}`

**Success — `200 OK`**
```json
{ "status": "CANCELLED", "message": "Compression job cancelled successfully" }
```

**Job not found — `404 Not Found`**
```json
{ "status": "ERROR", "message": "Job not found or already completed" }
```

### `GET /keep-alive`

Returns `200 OK` with the plain text `OK` and touches nothing else. The client calls it the moment the app opens, purely to start a sleeping server waking up.

### `GET /ready`

The readiness check the client polls while the server wakes up. The two checks run side by side, each with a short timeout.

**Ready — `200 OK`**
```json
{ "status": "UP", "services": { "storage": "UP", "ffmpeg": "UP" } }
```

**Not ready — `503 Service Unavailable`**
```json
{ "status": "DOWN", "services": { "storage": "UP", "ffmpeg": "DOWN" } }
```

| Service | Passes when |
|---|---|
| `storage` | The output folder exists, or can be created, and is writable |
| `ffmpeg` | `ffmpeg -version` starts and exits cleanly. Once it has passed, it is not run again |

Neither endpoint is scheduled. Both run only when something calls them.

## WebSocket — Real-Time Progress

- **Endpoint:** `/progress` (SockJS fallback enabled)
- **Broker destination:** `/topic/update-progress`
- **Message payload** (`CompressionProgress`):
```json
{ "filename": "video.mp4", "progress": 42.5, "message": "Compressing...", "jobId": "abc-123" }
```

The client subscribes once, on connection, and receives every job's progress on the same topic — the client is responsible for filtering by `jobId` if multiple jobs are ever tracked simultaneously (today's client only runs one compression at a time, so this isn't currently exercised, but the message shape supports it). Progress is capped at `99.9%` until the process genuinely exits; a separate `"Compression complete"` message at `100%` is sent afterward, distinct from the loop that reports live percentages.

## Compression Profiles

Profile parameters are defined per-strategy in `compression/profile/`, resolved at request time by `CompressionProfileRegistry`, and applied by `FfmpegCommandBuilder`.

| Profile | CRF | Preset | Audio bitrate | Intent |
|---|---|---|---|---|
| `SMALLER_FILE` | 32 | slow | 96k | Maximum compression, smallest output, longest processing time |
| `FASTER_UPLOAD` | 28 | ultrafast | 96k | Quick processing, moderate compression |
| `KEEP_QUALITY` | 18 | slow | 192k | Visually near-lossless; can occasionally produce output larger than the source for already-efficient input — see [Known Limitations](#known-limitations--production-notes) |

Adding a new profile means adding one enum constant and one new `@Component` implementing `CompressionProfileStrategy` — `CompressionProfileRegistry` discovers it automatically via Spring's `List<CompressionProfileStrategy>` injection. No existing code needs to change.

## Exception Handling

Every domain failure is a specific, named unchecked exception, mapped to an HTTP status by `GlobalExceptionHandler`. No `IOException` or generic `IllegalArgumentException`/`IllegalStateException` is thrown anywhere in application code — everything is a purpose-built exception type.

| Exception | HTTP Status | Client-facing message |
|---|---|---|
| `InvalidFileException` | 400 | Real exception message (safe to expose — describes what the client sent wrong) |
| `InvalidCompressionProfileException` | 400 | Real exception message |
| `ActiveJobNotFoundException` | 404 | Real exception message |
| `InsufficientDiskSpaceException` | 500 | Real exception message |
| `FileStorageException` | 500 | Real exception message |
| `VideoDurationProbeException` | 500 | Real exception message |
| `CompressionFailedException` | 500 | Real exception message |
| `CompressionTimeoutException` | 500 | Real exception message |
| `CompressionInterruptedException` | 500 | Real exception message |
| `OutputDirectoryException` | 500 | Real exception message |
| `CompressionProcessStartException` | 500 | Real exception message |
| `ResponseMappingException` | 500 | Real exception message |
| `CompressionProfileNotConfiguredException` | 500 | **Generic** — `"Compression profile is not available"`. The real message (which names the misconfigured profile) is logged server-side only, deliberately not exposed, since it describes internal server wiring rather than anything the client can act on |
| Anything else (`Exception.class` catch-all) | 500 | `"Unknown error occurred"` |

Every error response follows the same shape:
```json
{ "status": "ERROR", "message": "..." }
```

## Configuration

All configuration is centralized in `CompressionProperties` (`@ConfigurationProperties(prefix = "compression")`), bound from `application.properties`:

| Property | Purpose |
|---|---|
| `compression.output-folder` | Directory for temp uploads and compressed output |
| `compression.threads` | FFmpeg thread count; `0` = auto |
| `compression.timeout-minutes` | Max time a single compression job may run before being force-killed |
| `compression.max-file-size-bytes` | Upload size limit, shared between `MultipartConfig` and `FileValidator` |
| `compression.default-profile` | Fallback profile when the client omits `compressionProfile` |

Additional app-level properties:

| Property | Purpose |
|---|---|
| `app.base-url` / `server.port` | Server bind address/port |
| `app.api-version` / `app.title` | Controls the REST base path (`/api/v1`) |
| `app.cors.allowed-origin` | Allowed origin(s) for CORS and the WebSocket handshake — must match the deployed client's URL |

## Installation

Requires **Java 21**, **Maven** (or the bundled `./mvnw` wrapper), and **FFmpeg + FFprobe installed and available on the system `PATH`** — this backend shells out to both binaries directly; there is no bundled or embedded FFmpeg.

```bash
git clone <repository-url>
cd Video-compression-app

# verify ffmpeg/ffprobe are reachable
ffmpeg -version
ffprobe -version

./mvnw clean install
```

## Running the Application

```bash
./mvnw spring-boot:run
```

Starts on `http://localhost:5050` by default (per `application.properties`). Confirm `app.cors.allowed-origin` matches wherever your client is actually running (`http://localhost:2020` for local client development, per the client repository's `package.json`).

## Testing

```bash
mvn test
```

Runs the full suite — 97 tests spanning pure unit tests, Mockito-based collaborator mocking, real-filesystem tests via `@TempDir`, parameterized tests, and full HTTP-layer tests via `MockMvc` (including a dedicated exception-handling verification suite). A coverage report is generated automatically at `target/site/jacoco/index.html`.

**Deliberately not unit-tested:** `FfmpegProcessRunner` and `VideoDurationProbe` — both directly launch real OS processes (`ffmpeg`, `ffprobe`), which is better suited to an integration test with a real FFmpeg installation than a mocked unit test. See [Known Limitations & Production Notes](#known-limitations--production-notes).

## Build for Production

```bash
./mvnw clean package
```

Produces an executable JAR at `target/Video-compression-app-0.0.1-SNAPSHOT.jar`, runnable via:

```bash
java -jar target/Video-compression-app-0.0.1-SNAPSHOT.jar
```

## Deployment

This service is deployed on [Render](https://render.com/) as a free Docker web service, built from the `Dockerfile` in this folder.

| Render setting | Value |
|---|---|
| Runtime | Docker |
| Root Directory | `Video-compression-app` |
| Health Check Path | `/api/v1/keep-alive` |

| Environment variable | Purpose |
|---|---|
| `PORT` | Set by Render and read by `server.port` |
| `CORS_ALLOWED_ORIGIN` | The deployed client's origin, with no trailing slash |
| `COMPRESSION_OUTPUT_FOLDER` | A writable folder; `/tmp/compressed-videos` on Render |
| `COMPRESSION_THREADS`, `COMPRESSION_TIMEOUT_MINUTES`, `COMPRESSION_MAX_FILE_SIZE_BYTES`, `COMPRESSION_DEFAULT_PROFILE` | Optional overrides of the defaults in `application.properties` |

**Cold starts.** A free Render service is put to sleep after about 15 minutes without traffic, and the next request waits for the container and the JVM to start. Nothing on the server pings itself to stay awake. Instead the client calls `GET /keep-alive` as soon as it opens, polls `GET /ready` until it answers 200, and repeats that check every 4 minutes while the app is on screen. The Dockerfile starts the JVM with `-XX:TieredStopAtLevel=1 -XX:+UseSerialGC -Xss512k` to shorten start-up on the small instance. The heap is left at its default share because FFmpeg runs as a separate process in the same 512 MB container.

**Requirements for a working deployment:**
- **FFmpeg and FFprobe must be present in the deploy environment.** Render's standard Java runtime does not include them by default — a Docker deployment with FFmpeg installed in the image (e.g. via `apt-get install ffmpeg` in a Debian-based base image) is the most reliable path.
- **`compression.output-folder` must point at a writable, persistent-enough directory** for the deploy environment. Render's filesystem is ephemeral on most plans — compressed files should be treated as temporary and downloaded/relocated promptly, not relied upon to persist across deploys or restarts.
- **`app.cors.allowed-origin`** must be updated to the deployed client's real origin — `localhost` values only work for local development.
- **Environment-specific configuration** (port, output folder, CORS origin) is read from environment variables through Spring placeholders in `application.properties`, each with a default for local development.

## Known Limitations & Production Notes

Documented honestly, not hidden — these are real, open items worth addressing before or shortly after a production deploy:

- **Free-tier memory.** The Render free instance has 512 MB shared by the JVM and FFmpeg, so large videos can be slow or can end the container. Lower `COMPRESSION_MAX_FILE_SIZE_BYTES` to refuse files the instance cannot handle.
- **`KEEP_QUALITY` can produce output larger than the input** for already-efficient source video, since CRF-based encoding targets a quality level, not a size ceiling. Documented and handled gracefully on the client side (correctly labeled "X% larger than original" rather than a misleading negative percentage); a true fix would mean probing source bitrate and capping output via `-maxrate`/`-bufsize`, not yet implemented.
- **`FfmpegProcessRunner` and `VideoDurationProbe` have no automated test coverage** — they require a real FFmpeg installation to test meaningfully; covering them would mean adding a genuine integration test suite, distinct from the unit test suite that exists today.
- **No authentication or rate limiting** on the compression endpoint — anyone who can reach the deployed URL can submit compression jobs. Worth adding before any public-facing deployment beyond personal/portfolio use.
- **Compressed output files are never automatically deleted** after being produced — only temporary *input* files are cleaned up (`fileStorageService.cleanUp`). Over time, compressed output will accumulate on disk unless a retention/cleanup policy is added.

## Future Improvements

- Real bitrate-capping for `KEEP_QUALITY` to prevent output-larger-than-input cases
- Integration test suite covering real FFmpeg invocation
- Authentication and per-client rate limiting
- Scheduled cleanup of old compressed output files
- Job queueing for multiple concurrent compression requests
- GPU-accelerated encoding, where the deploy environment supports it

## Contributing

Contributions are welcome. Please open an issue to discuss significant changes before submitting a pull request.

## License

Distributed under the MIT License. See [`LICENSE`](LICENSE) for the full text.

## Author

**Eze Moses John**
Built by Buildingwitheze incorp.

## Acknowledgements

- [FFmpeg](https://ffmpeg.org/) — the compression engine this entire service is built around
- [Spring Boot](https://spring.io/projects/spring-boot) — application framework and WebSocket/STOMP support
- [JUnit 5](https://junit.org/junit5/), [Mockito](https://site.mockito.org/), and [JaCoCo](https://www.jacoco.org/jacoco/) — the testing and coverage toolchain