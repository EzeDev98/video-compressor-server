package com.video.compression.app.service;

import com.video.compression.app.response.SuccessResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

public interface VideoService {

    CompletableFuture<SuccessResponse> compressVideoAsync(MultipartFile file, String originalFilename);
    SuccessResponse compressVideo(MultipartFile file, String originalFilename) throws IOException, InterruptedException;
}
