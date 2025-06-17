package com.video.compression.app.controller;

import com.video.compression.app.response.SuccessResponse;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.service.VideoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@CrossOrigin(origins = "*")
@RequestMapping("${app.title}")
@RestController
public class VideoController {

    private static final Logger logger = LoggerFactory.getLogger(VideoController.class);

    private final VideoService videoService;
    private final CompressionJobService jobService;

    public VideoController(VideoService videoService, CompressionJobService jobService) {
        this.videoService = videoService;
        this.jobService = jobService;
    }

    @PostMapping("/video/compress")
    public CompletableFuture<ResponseEntity<SuccessResponse>> compressVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "filename", required = false) String filename,
            @RequestParam("jobId") String jobId) {

        logger.info("Received file: {}", file.getOriginalFilename());
        String originalFilename = filename != null ? filename : file.getOriginalFilename();

        return videoService.compressVideoAsync(file, originalFilename, jobId)
                .thenApply(ResponseEntity::ok)
                .exceptionally(ex -> {
                    // Create error response with consistent structure
                    SuccessResponse errorResponse = new SuccessResponse();

                    if (ex.getCause() instanceof IllegalArgumentException) {
                        errorResponse.setStatus("error");
                        errorResponse.setMessage(ex.getCause().getMessage());
                        return ResponseEntity.badRequest().body(errorResponse);
                    } else if (ex.getCause() instanceof IOException) {
                        errorResponse.setStatus("error");
                        errorResponse.setMessage("Compression failed: " + ex.getCause().getMessage());
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(errorResponse);
                    }

                    errorResponse.setStatus("error");
                    errorResponse.setMessage("Unknown error occurred");
                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(errorResponse);
                });
    }

    @PostMapping("/video/cancel/{jobId}")
    public ResponseEntity<?> cancelCompression(@PathVariable String jobId) {
        SuccessResponse successResponse = jobService.cancelJob(jobId);
        return ResponseEntity.ok(successResponse);
    }
}
