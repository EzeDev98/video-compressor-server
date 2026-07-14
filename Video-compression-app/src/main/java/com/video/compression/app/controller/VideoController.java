package com.video.compression.app.controller;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.dto.CompressionSuccessResponse;
import com.video.compression.app.dto.JobStatusResponse;
import com.video.compression.app.exception.InvalidCompressionProfileException;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.service.VideoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.CompletableFuture;

@RequestMapping("${app.title}")
@RestController
public class VideoController {

    private static final Logger log = LoggerFactory.getLogger(VideoController.class);

    private final VideoService videoService;
    private final CompressionJobService jobService;

    public VideoController(VideoService videoService, CompressionJobService jobService) {
        this.videoService = videoService;
        this.jobService = jobService;
    }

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
}