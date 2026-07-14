package com.video.compression.app.service.impl;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.dto.CompressionSuccessResponse;
import com.video.compression.app.service.VideoService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.CompletableFuture;

@Service
public class VideoServiceImpl implements VideoService {

    private final VideoCompressionExecutorService executorService;
    private final CompressionProperties compressionProperties;

    public VideoServiceImpl(VideoCompressionExecutorService executorService, CompressionProperties compressionProperties) {
        this.executorService = executorService;
        this.compressionProperties = compressionProperties;
    }

    @Override
    @Async
    public CompletableFuture<CompressionSuccessResponse> compressVideoAsync(MultipartFile file, String originalFilename, String jobId, CompressionProfile profile) {
        try {
            CompressionProfile resolvedProfile = profile != null ? profile : compressionProperties.getDefaultProfile();
            CompressionSuccessResponse response = executorService.compressVideo(file, originalFilename, jobId, resolvedProfile);
            return CompletableFuture.completedFuture(response);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}