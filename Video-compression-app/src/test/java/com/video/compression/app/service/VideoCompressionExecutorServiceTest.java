package com.video.compression.app.service;

import com.video.compression.app.compression.ffmpeg.CompressionProgressTracker;
import com.video.compression.app.compression.ffmpeg.FfmpegCommandBuilder;
import com.video.compression.app.compression.ffmpeg.FfmpegProcessRunner;
import com.video.compression.app.compression.ffmpeg.VideoDurationProbe;
import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.dto.CompressionSuccessResponse;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.enums.ResponseStatus;
import com.video.compression.app.exception.CompressionTimeoutException;
import com.video.compression.app.exception.InvalidFileException;
import com.video.compression.app.mapper.ResponseMapper;

import com.video.compression.app.service.impl.VideoCompressionExecutorService;
import com.video.compression.app.storage.FileStorageService;
import com.video.compression.app.storage.PathResolver;
import com.video.compression.app.validator.CompressionResultValidator;
import com.video.compression.app.validator.DiskSpaceValidator;
import com.video.compression.app.validator.FileValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoCompressionExecutorServiceTest {

    @Mock private CompressionJobService jobService;
    @Mock private FileValidator fileValidator;
    @Mock private DiskSpaceValidator diskSpaceValidator;
    @Mock private CompressionResultValidator compressionResultValidator;
    @Mock private PathResolver pathResolver;
    @Mock private FileStorageService fileStorageService;
    @Mock private ResponseMapper mapper;
    @Mock private VideoDurationProbe durationProbe;
    @Mock private FfmpegCommandBuilder commandBuilder;
    @Mock private FfmpegProcessRunner processRunner;
    @Mock private CompressionProgressTracker compressionProgressTracker;
    @Mock private MultipartFile multipartFile;
    @Mock private Process mockProcess;

    private CompressionProperties compressionProperties;
    private VideoCompressionExecutorService executorService;

    private final Path tempInputPath = Path.of("/tmp/out/temp_abc_video.mp4");
    private final Path outputPath = Path.of("/tmp/out/compressed_video.mp4");
    private final Path folderPath = Path.of("/tmp/out");

    @BeforeEach
    void setUp() {
        compressionProperties = new CompressionProperties();
        compressionProperties.setOutputFolder("/tmp/out");
        compressionProperties.setTimeoutMinutes(60);

        executorService = new VideoCompressionExecutorService(
                compressionProperties, jobService, fileValidator, diskSpaceValidator,
                compressionResultValidator, pathResolver, fileStorageService, mapper,
                durationProbe, commandBuilder, processRunner, compressionProgressTracker
        );
    }

    private void givenHappyPathUpToProcessStart() throws InterruptedException {
        when(pathResolver.prepareOutputDirectory(anyString())).thenReturn(folderPath);
        when(pathResolver.createTempFilePath(anyString(), anyString())).thenReturn(tempInputPath);
        when(pathResolver.createOutputPath(anyString(), anyString())).thenReturn(outputPath);
        when(multipartFile.getSize()).thenReturn(500L);
        when(durationProbe.getTotalVideoDuration(tempInputPath)).thenReturn(60.0);
        when(commandBuilder.build(eq(tempInputPath), eq(outputPath), any())).thenReturn(List.of("ffmpeg"));
        when(processRunner.run(anyList())).thenReturn(mockProcess);
        when(compressionProgressTracker.trackCompressionProgress(any(), anyDouble(), any(), anyString(), anyString())).thenReturn(new Thread());
    }

    @Test
    void shouldCompressVideoSuccessfullyAndReturnMappedResponse() throws Exception {
        givenHappyPathUpToProcessStart();
        when(mockProcess.waitFor(60L, TimeUnit.MINUTES)).thenReturn(true);
        when(mockProcess.exitValue()).thenReturn(0);
        CompressionSuccessResponse expectedResponse = new CompressionSuccessResponse(ResponseStatus.COMPLETED, "ok", outputPath.toString(), 500, 200, 60.0, "/video/download/path");
        when(mapper.createSuccessResponse(tempInputPath, outputPath)).thenReturn(expectedResponse);

        CompressionSuccessResponse result = executorService.compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.KEEP_QUALITY);

        assertEquals(expectedResponse, result);
        verify(jobService).registerJob(eq("job-1"), eq(mockProcess));
        verify(compressionResultValidator).validateCompressionResult(outputPath, 0);
    }

    @Test
    void shouldAlwaysCleanUpJobAndTempFileEvenOnSuccess() throws Exception {
        givenHappyPathUpToProcessStart();
        when(mockProcess.waitFor(60L, TimeUnit.MINUTES)).thenReturn(true);
        when(mockProcess.exitValue()).thenReturn(0);
        when(mapper.createSuccessResponse(any(), any())).thenReturn(new CompressionSuccessResponse(ResponseStatus.COMPLETED, "ok", "x", 1, 1, 1.0, "/video/download/path"));

        executorService.compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.KEEP_QUALITY);

        verify(jobService).cleanupJob("job-1");
        verify(fileStorageService).cleanUp(tempInputPath);
    }

    @Test
    void shouldThrowCompressionTimeoutExceptionAndDestroyProcessWhenTimeoutElapses() throws Exception {
        givenHappyPathUpToProcessStart();
        when(mockProcess.waitFor(60L, TimeUnit.MINUTES)).thenReturn(false);

        assertThrows(CompressionTimeoutException.class, () -> executorService.compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.KEEP_QUALITY));

        verify(mockProcess).destroyForcibly();
        verify(jobService).cleanupJob("job-1");
        verify(fileStorageService).cleanUp(tempInputPath);
    }

    @Test
    void shouldShortCircuitAndNeverStartProcessWhenFileValidationFails() {
        doThrow(new InvalidFileException("bad file")).when(fileValidator).validateInputFile(multipartFile);

        assertThrows(InvalidFileException.class, () -> executorService.compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.KEEP_QUALITY));

        verifyNoInteractions(processRunner);
        verifyNoInteractions(jobService);
    }

    @Test
    void shouldRunStepsInCorrectOrder() throws Exception {
        givenHappyPathUpToProcessStart();
        when(mockProcess.waitFor(60L, TimeUnit.MINUTES)).thenReturn(true);
        when(mockProcess.exitValue()).thenReturn(0);
        when(mapper.createSuccessResponse(any(), any())).thenReturn(new CompressionSuccessResponse(ResponseStatus.COMPLETED, "ok", "x", 1, 1, 1.0, "/video/download/path"));

        executorService.compressVideo(multipartFile, "video.mp4", "job-1", CompressionProfile.KEEP_QUALITY);

        InOrder inOrder = inOrder(fileValidator, processRunner, jobService, compressionResultValidator);
        inOrder.verify(fileValidator).validateInputFile(multipartFile);
        inOrder.verify(processRunner).run(anyList());
        inOrder.verify(jobService).registerJob(eq("job-1"), eq(mockProcess));
        inOrder.verify(compressionResultValidator).validateCompressionResult(outputPath, 0);
        inOrder.verify(jobService).cleanupJob("job-1");
    }
}