package com.video.compression.app.service;

import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.dto.CompressionSuccessResponse;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.enums.ResponseStatus;
import com.video.compression.app.exception.InvalidFileException;
import com.video.compression.app.service.impl.VideoCompressionExecutorService;
import com.video.compression.app.service.impl.VideoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoServiceImplTest {

    @Mock
    private VideoCompressionExecutorService executorService;

    @Mock
    private MultipartFile multipartFile;

    private CompressionProperties compressionProperties;
    private VideoServiceImpl videoService;

    @BeforeEach
    void setUp() {
        compressionProperties = new CompressionProperties();
        compressionProperties.setDefaultProfile(CompressionProfile.KEEP_QUALITY);
        videoService = new VideoServiceImpl(executorService, compressionProperties);
    }

    @Test
    void shouldCompleteFutureWithResponseWhenExecutorSucceeds() throws Exception {
        CompressionSuccessResponse expected = new CompressionSuccessResponse(
                ResponseStatus.COMPLETED, "ok", "path", 100, 50, 50.0, "/video/download/path");
        when(executorService.compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.SMALLER_FILE)).thenReturn(expected);
        CompletableFuture<CompressionSuccessResponse> future = videoService.compressVideoAsync(multipartFile, "video.mp4", "job-1", CompressionProfile.SMALLER_FILE);
        assertEquals(expected, future.get());
    }

    @Test
    void shouldUseCallerSpecifiedProfileWhenOneIsProvided() throws Exception {
        when(executorService.compressVideo(any(), any(), any(), eq(CompressionProfile.FASTER_UPLOAD)))
                .thenReturn(new CompressionSuccessResponse(ResponseStatus.COMPLETED, "ok", "path", 1, 1, 1.0, "/video/download/path"));
        videoService.compressVideoAsync(multipartFile, "video.mp4", "job-1", CompressionProfile.FASTER_UPLOAD).get();
        verify(executorService).compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.FASTER_UPLOAD);
    }

    @Test
    void shouldFallBackToConfiguredDefaultProfileWhenNoneIsProvided() throws Exception {
        when(executorService.compressVideo(any(), any(), any(), eq(CompressionProfile.KEEP_QUALITY)))
                .thenReturn(new CompressionSuccessResponse(ResponseStatus.COMPLETED, "ok", "path", 1, 1, 1.0, "/video/download/path"));
        videoService.compressVideoAsync(multipartFile, "video.mp4", "job-1", null).get();
        verify(executorService).compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.KEEP_QUALITY);
    }

    @Test
    void shouldCompleteFutureExceptionallyWhenExecutorThrows() {
        when(executorService.compressVideo(any(), any(), any(), any())).thenThrow(new InvalidFileException("bad file"));
        CompletableFuture<CompressionSuccessResponse> future = videoService.compressVideoAsync(multipartFile, "video.mp4", "job-1", CompressionProfile.KEEP_QUALITY);
        assertTrue(future.isCompletedExceptionally());
        ExecutionException executionException = assertThrows(ExecutionException.class, future::get);
        assertInstanceOf(InvalidFileException.class, executionException.getCause());
    }
}