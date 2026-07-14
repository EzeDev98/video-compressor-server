package com.video.compression.app.service.impl;

import com.video.compression.app.compression.ffmpeg.FfmpegCommandBuilder;
import com.video.compression.app.compression.ffmpeg.FfmpegProcessRunner;
import com.video.compression.app.compression.ffmpeg.CompressionProgressTracker;
import com.video.compression.app.compression.ffmpeg.VideoDurationProbe;
import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.dto.CompressionSuccessResponse;
import com.video.compression.app.exception.CompressionInterruptedException;
import com.video.compression.app.exception.CompressionTimeoutException;
import com.video.compression.app.mapper.ResponseMapper;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.storage.FileStorageService;
import com.video.compression.app.storage.PathResolver;
import com.video.compression.app.validator.CompressionResultValidator;
import com.video.compression.app.validator.DiskSpaceValidator;
import com.video.compression.app.validator.FileValidator;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class VideoCompressionExecutorService {

    private final CompressionProperties compressionProperties;
    private final CompressionJobService jobService;
    private final FileValidator fileValidator;
    private final DiskSpaceValidator diskSpaceValidator;
    private final CompressionResultValidator compressionResultValidator;
    private final PathResolver pathResolver;
    private final FileStorageService fileStorageService;
    private final ResponseMapper mapper;
    private final VideoDurationProbe durationProbe;
    private final FfmpegCommandBuilder commandBuilder;
    private final FfmpegProcessRunner processRunner;
    private final CompressionProgressTracker compressionProgressTracker;

    public VideoCompressionExecutorService(CompressionProperties compressionProperties, CompressionJobService jobService, FileValidator fileValidator, DiskSpaceValidator diskSpaceValidator, CompressionResultValidator compressionResultValidator, PathResolver pathResolver, FileStorageService fileStorageService, ResponseMapper mapper, VideoDurationProbe durationProbe, FfmpegCommandBuilder commandBuilder, FfmpegProcessRunner processRunner, CompressionProgressTracker compressionProgressTracker) {
        this.compressionProperties = compressionProperties;
        this.jobService = jobService;
        this.fileValidator = fileValidator;
        this.diskSpaceValidator = diskSpaceValidator;
        this.compressionResultValidator = compressionResultValidator;
        this.pathResolver = pathResolver;
        this.fileStorageService = fileStorageService;
        this.mapper = mapper;
        this.durationProbe = durationProbe;
        this.commandBuilder = commandBuilder;
        this.processRunner = processRunner;
        this.compressionProgressTracker = compressionProgressTracker;
    }

    public CompressionSuccessResponse compressVideo(MultipartFile file, String originalFilename, String jobId, CompressionProfile profile) {
        fileValidator.validateInputFile(file);
        Path folderPath = pathResolver.prepareOutputDirectory(compressionProperties.getOutputFolder());
        diskSpaceValidator.checkDiskSpace(file.getSize(), folderPath);

        Path tempInputPath = pathResolver.createTempFilePath(originalFilename, compressionProperties.getOutputFolder());
        Path outputPath = pathResolver.createOutputPath(originalFilename, compressionProperties.getOutputFolder());

        try {
            fileStorageService.saveUploadedFile(file, tempInputPath);
            double totalDuration = durationProbe.getTotalVideoDuration(tempInputPath);

            List<String> command = commandBuilder.build(tempInputPath, outputPath, profile);
            Process process = processRunner.run(command);
            jobService.registerJob(jobId, process);

            AtomicReference<Double> progress = new AtomicReference<>(0.0);
            Thread progressTracker = compressionProgressTracker.trackCompressionProgress(process, totalDuration, progress, originalFilename, jobId);

            waitForCompressionCompletion(process);
            progressTracker.join();

            compressionResultValidator.validateCompressionResult(outputPath, process.exitValue());
            return mapper.createSuccessResponse(tempInputPath, outputPath);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CompressionInterruptedException("Compression was interrupted for file: " + originalFilename, e);
        } finally {
            jobService.cleanupJob(jobId);
            fileStorageService.cleanUp(tempInputPath);
        }
    }

    private void waitForCompressionCompletion(Process process) {
        boolean finished;
        try {
            finished = process.waitFor(compressionProperties.getTimeoutMinutes(), TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CompressionInterruptedException("Interrupted while waiting for compression to complete", e);
        }

        if (!finished) {
            process.destroyForcibly();
            throw new CompressionTimeoutException(String.format("FFmpeg process timed out after %d minutes", compressionProperties.getTimeoutMinutes()));
        }
    }
}