package com.video.compression.app.exception;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ExceptionThrowingTestController {

    @GetMapping("/test-exceptions/{exceptionName}")
    public void throwException(@PathVariable String exceptionName) {
        switch (exceptionName) {
            case "activeJobNotFound" -> throw new ActiveJobNotFoundException("Job not found or already completed");
            case "invalidFile" -> throw new InvalidFileException("Invalid file type: text/plain");
            case "invalidProfile" -> throw new InvalidCompressionProfileException("Invalid compressionProfile: ULTRA_MODE");
            case "insufficientDiskSpace" -> throw new InsufficientDiskSpaceException("Insufficient disk space. Required: 500 MB, Available: 100 MB");
            case "fileStorage" -> throw new FileStorageException("Failed to save temporary file: /tmp/video.mp4");
            case "videoDurationProbe" -> throw new VideoDurationProbeException("Could not determine video duration for: /tmp/video.mp4", null);
            case "compressionFailed" -> throw new CompressionFailedException("FFmpeg compression failed. Exit code: 1");
            case "compressionTimeout" -> throw new CompressionTimeoutException("FFmpeg process timed out after 60 minutes");
            case "compressionInterrupted" -> throw new CompressionInterruptedException("Compression was interrupted for file: video.mp4", new InterruptedException());
            case "compressionProfileNotConfigured" -> throw new CompressionProfileNotConfiguredException("No compression strategy registered for profile: KEEP_QUALITY");
            case "outputDirectory" -> throw new OutputDirectoryException("Failed to prepare output directory: /tmp/out", new java.io.IOException("permission denied"));
            case "compressionProcessStart" -> throw new CompressionProcessStartException("Failed to start FFmpeg process", new java.io.IOException("ffmpeg not found"));
            case "responseMapping" -> throw new ResponseMappingException("Failed to read file size while building success response for: /tmp/out.mp4", new java.io.IOException("file not found"));
            case "unknown" -> throw new RuntimeException("Something truly unexpected");
            default -> throw new IllegalArgumentException("No such test exception: " + exceptionName);
        }
    }
}