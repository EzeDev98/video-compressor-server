package com.video.compression.app.service.impl;

import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.response.SuccessResponse;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.service.VideoService;
import com.video.compression.app.service.WebSocketService;
import com.video.compression.app.utils.ResponseMapper;
import com.video.compression.app.utils.UtilityService;
import com.video.compression.app.utils.ValidatorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class VideoServiceImpl implements VideoService {

    private final VideoCompressionExecutorService executorService;

    public VideoServiceImpl(VideoCompressionExecutorService executorService) {
        this.executorService = executorService;
    }

    @Override
    @Async
    public CompletableFuture<SuccessResponse> compressVideoAsync(MultipartFile file, String originalFilename, String jobId) {
        try {
            SuccessResponse response = executorService.compressVideo(file, originalFilename, jobId);
            return CompletableFuture.completedFuture(response);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}