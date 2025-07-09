package com.video.compression.app.service.impl;

import com.video.compression.app.response.SuccessResponse;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.utils.ResponseMapper;
import com.video.compression.app.utils.UtilityService;
import com.video.compression.app.utils.ValidatorService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class VideoCompressionExecutorService {

    @Value("${compressed.videos.folder}")
    private String compressedVideosFolder;

    @Value("${compression.timeout.minutes:60}")
    private int compressionTimeout;

    private final CompressionJobService jobService;
    private final ValidatorService validator;
    private final UtilityService utils;
    private final ResponseMapper mapper;
    private final FfmpegProcessManager processManager;
    private final CompressionProgressTracker compressionProgressTracker;

    public VideoCompressionExecutorService(CompressionJobService jobService, ValidatorService validator, UtilityService utils, ResponseMapper mapper, FfmpegProcessManager processManager, CompressionProgressTracker compressionProgressTracker) {
        this.jobService = jobService;
        this.validator = validator;
        this.utils = utils;
        this.mapper = mapper;
        this.processManager = processManager;
        this.compressionProgressTracker = compressionProgressTracker;
    }

    public SuccessResponse compressVideo(MultipartFile file, String originalFilename, String jobId)
            throws IOException, InterruptedException {
        validator.validateInputFile(file);
        Path folderPath = utils.prepareOutputDirectory(compressedVideosFolder);
        validator.checkDiskSpace(file.getSize(), folderPath);

        Path tempInputPath = utils.createTempFilePath(originalFilename, compressedVideosFolder);
        Path outputPath = utils.createOutputPath(originalFilename, compressedVideosFolder);

        try {
            utils.saveUploadedFile(file, tempInputPath);
            double totalDuration = processManager.getTotalVideoDuration(tempInputPath);

            Process process = processManager.startCompressionProcess(tempInputPath, outputPath);
            jobService.registerJob(jobId, process);

            AtomicReference<Double> progress = new AtomicReference<>(0.0);
            Thread progressTracker = compressionProgressTracker.trackCompressionProgress(process,
                    totalDuration, progress, originalFilename, jobId);

            waitForCompressionCompletion(process);
            progressTracker.join();

            validator.validateCompressionResult(outputPath, process.exitValue());
            return mapper.createSuccessResponse(tempInputPath, outputPath);
        } finally {
            jobService.cleanupJob(jobId);
            utils.cleanUp(tempInputPath);
        }
    }

    private void waitForCompressionCompletion(Process process) throws IOException, InterruptedException {
        boolean finished = process.waitFor(compressionTimeout, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            throw new IOException(String.format(
                    "FFmpeg process timed out after %d minutes", compressionTimeout));
        }
    }
}
