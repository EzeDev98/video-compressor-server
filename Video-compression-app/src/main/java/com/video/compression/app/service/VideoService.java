package com.video.compression.app.service;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.dto.CompressionSuccessResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.CompletableFuture;

public interface VideoService {
    CompletableFuture<CompressionSuccessResponse> compressVideoAsync(MultipartFile file, String originalFilename, String jobId, CompressionProfile profile);
}