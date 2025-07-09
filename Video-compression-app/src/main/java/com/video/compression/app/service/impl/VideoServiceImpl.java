package com.video.compression.app.service.impl;


import com.video.compression.app.response.SuccessResponse;
import com.video.compression.app.service.VideoService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.CompletableFuture;

@Service
public class VideoServiceImpl implements VideoService {

    private final VideoCompressionExecutorService executorService;

    public VideoServiceImpl(VideoCompressionExecutorService executorService) {
        this.executorService = executorService;
    }

    @Override
    @Async
    public CompletableFuture<SuccessResponse> compressVideoAsync(MultipartFile file,
                                                                 String originalFilename, String jobId) {
        try {
            SuccessResponse response = executorService.compressVideo(file, originalFilename, jobId);
            return CompletableFuture.completedFuture(response);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}