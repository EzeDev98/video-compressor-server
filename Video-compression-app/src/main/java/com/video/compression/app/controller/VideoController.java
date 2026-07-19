package com.video.compression.app.controller;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.dto.CompressionSuccessResponse;
import com.video.compression.app.dto.JobStatusResponse;
import com.video.compression.app.exception.InvalidCompressionProfileException;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.service.VideoService;
import com.video.compression.app.storage.FileDownloadService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor
@RequestMapping("${app.title}")
@RestController
public class VideoController {

    private static final Logger log = LoggerFactory.getLogger(VideoController.class);
    private final FileDownloadService fileDownloadService;
    private final VideoService videoService;
    private final CompressionJobService jobService;


    @PostMapping("/video/compress")
    public CompletableFuture<ResponseEntity<CompressionSuccessResponse>> compressVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "filename", required = false) String filename,
            @RequestParam("jobId") String jobId,
            @RequestParam(value = "compressionProfile", required = false) String compressionProfile) {

        log.info("Received file: {}", file.getOriginalFilename());
        String originalFilename = filename != null ? filename : file.getOriginalFilename();
        CompressionProfile profile = parseProfile(compressionProfile);

        return videoService.compressVideoAsync(file, originalFilename, jobId, profile)
                .thenApply(ResponseEntity::ok);
    }

    @PostMapping("/video/cancel/{jobId}")
    public ResponseEntity<JobStatusResponse> cancelCompression(@PathVariable String jobId) {
        JobStatusResponse response = jobService.cancelJob(jobId);
        return ResponseEntity.ok(response);
    }

    private CompressionProfile parseProfile(String rawProfile) {
        if (rawProfile == null || rawProfile.isBlank()) {
            return null;
        }
        try {
            return CompressionProfile.valueOf(rawProfile.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidCompressionProfileException("Invalid compressionProfile: " + rawProfile);
        }
    }

    @GetMapping("/video/download/{filename}")
    public ResponseEntity<StreamingResponseBody> downloadCompressedVideo(@PathVariable String filename) {
        Resource resource = fileDownloadService.loadAsResource(filename);

        StreamingResponseBody body = outputStream -> {
            try (InputStream inputStream = resource.getInputStream()) {
                inputStream.transferTo(outputStream);
                fileDownloadService.deleteAfterDownload(filename);
            }
        };

        long contentLength;
        try {
            contentLength = resource.contentLength();
        } catch (IOException e) {
            contentLength = -1;
        }

        ResponseEntity.BodyBuilder responseBuilder = ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM);

        return contentLength >= 0
                ? responseBuilder.contentLength(contentLength).body(body)
                : responseBuilder.body(body);
    }
}