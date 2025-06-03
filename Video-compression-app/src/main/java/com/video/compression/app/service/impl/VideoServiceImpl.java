package com.video.compression.app.service.impl;

import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.response.SuccessResponse;
import com.video.compression.app.service.VideoService;
import com.video.compression.app.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger logger = LoggerFactory.getLogger(VideoServiceImpl.class);

    private final WebSocketService webSocketService;

    @Value("${compressed.videos.folder}")
    private String compressedVideosFolder;

    @Value("${compression.timeout.minutes:60}")
    private int compressionTimeout;

    @Value("${compression.threads:0}")
    private int ffmpegThreads;

    @Value("${compression.crf:28}")
    private int crfValue;

    @Value("${compression.preset:medium}")
    private String presetValue;

    public VideoServiceImpl(WebSocketService webSocketService) {
        this.webSocketService = webSocketService;
    }

    @Override
    @Async
    public CompletableFuture<SuccessResponse> compressVideoAsync(MultipartFile file, String originalFilename) {
        try {
            SuccessResponse response = compressVideo(file, originalFilename);
            return CompletableFuture.completedFuture(response);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    @Override
    public SuccessResponse compressVideo(MultipartFile file, String originalFilename)
            throws IOException, InterruptedException {
        validateInputFile(file);
        Path folderPath = prepareOutputDirectory();
        checkDiskSpace(file.getSize(), folderPath);

        Path tempInputPath = createTempFilePath(originalFilename);
        Path outputPath = createOutputPath(originalFilename);

        try {
            saveUploadedFile(file, tempInputPath);
            double totalDuration = getTotalVideoDuration(tempInputPath);
            AtomicReference<Double> progress = new AtomicReference<>(0.0);

            Process process = startCompressionProcess(tempInputPath, outputPath);
            Thread progressTracker = trackCompressionProgress(process, totalDuration, progress, originalFilename);

            waitForCompressionCompletion(process);
            progressTracker.join();

            validateCompressionResult(outputPath, process.exitValue());
            return createSuccessResponse(tempInputPath, outputPath);
        } finally {
            cleanUp(tempInputPath);
        }
    }

    private void validateInputFile(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("video")) {
            throw new IllegalArgumentException("Invalid file type: " + contentType);
        }
        if (file.getSize() > 2L * 1024 * 1024 * 1024) {
            throw new IllegalArgumentException("File size exceeds maximum limit of 2GB");
        }
    }

    private Path prepareOutputDirectory() throws IOException {
        Path folderPath = Paths.get(compressedVideosFolder).toAbsolutePath().normalize();
        Files.createDirectories(folderPath);
        return folderPath;
    }

    private void checkDiskSpace(long fileSize, Path folderPath) throws IOException {
        long requiredSpace = fileSize * 2;
        long availableSpace = folderPath.toFile().getUsableSpace();
        if (availableSpace < requiredSpace) {
            throw new IOException(String.format(
                    "Insufficient disk space. Required: %d MB, Available: %d MB",
                    requiredSpace / (1024 * 1024),
                    availableSpace / (1024 * 1024))
            );
        }
    }

    private Path createTempFilePath(String originalFilename) {
        String safeFilename = sanitizeFilename(originalFilename);
        String uuid = UUID.randomUUID().toString();
        return Paths.get(compressedVideosFolder).resolve("temp_" + uuid + "_" + safeFilename);
    }

    private Path createOutputPath(String originalFilename) {
        String safeFilename = sanitizeFilename(originalFilename);
        return Paths.get(compressedVideosFolder).resolve("compressed_" + safeFilename);
    }

    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9.-]", "_");
    }

    private void saveUploadedFile(MultipartFile file, Path tempInputPath) throws IOException {
        file.transferTo(tempInputPath);
        if (!Files.exists(tempInputPath)) {
            throw new IOException("Failed to save temporary file: " + tempInputPath);
        }
        if (Files.size(tempInputPath) == 0) {
            throw new IOException("Saved temporary file is empty: " + tempInputPath);
        }
    }

    private Process startCompressionProcess(Path inputPath, Path outputPath) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(
                "ffmpeg",
                "-i", inputPath.toString(),
                "-vcodec", "libx264",
                "-crf", String.valueOf(crfValue),
                "-preset", presetValue,
                "-acodec", "aac",
                "-b:a", "96k",
                "-movflags", "+faststart",
                "-threads", ffmpegThreads > 0 ? String.valueOf(ffmpegThreads) : "auto",
                "-max_muxing_queue_size", "1024",
                "-y",
                outputPath.toString(),
                "-progress", "pipe:1"
        );

        builder.redirectErrorStream(true);
        logger.info("Starting compression for file: {}", inputPath.getFileName());
        logger.debug("FFmpeg command: {}", String.join(" ", builder.command()));

        return builder.start();
    }

    private Thread trackCompressionProgress(Process process, double totalDuration,
                                            AtomicReference<Double> progress,
                                            String filename) {
        Thread progressTracker = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("out_time=")) {
                        double currentTime = parseTimeToSeconds(line.replace("out_time=", "").trim());
                        double percent = Math.min((currentTime / totalDuration) * 100, 99.9);
                        progress.set(percent);
                        logger.debug("Compression progress: {}%", String.format("%.1f", percent));

                        // Send progress update
                        CompressionProgress progressUpdate = new CompressionProgress(
                                filename, percent, "Compressing...", null
                        );
                        webSocketService.sendProgressUpdate(progressUpdate);
                    }
                }
                // Send completion message
                CompressionProgress progressUpdate = new CompressionProgress(
                        filename, 100.0, "Compression complete", null
                );
                webSocketService.sendProgressUpdate(progressUpdate);
            } catch (IOException e) {
                logger.warn("Error reading FFmpeg output", e);
            }
        });
        progressTracker.start();
        return progressTracker;
    }

    private void waitForCompressionCompletion(Process process) throws IOException, InterruptedException {
        boolean finished = process.waitFor(compressionTimeout, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            throw new IOException(String.format(
                    "FFmpeg process timed out after %d minutes", compressionTimeout));
        }
    }

    private void validateCompressionResult(Path outputPath, int exitCode) throws IOException {
        if (exitCode != 0) {
            throw new IOException("FFmpeg compression failed. Exit code: " + exitCode);
        }
        if (!Files.exists(outputPath)) {
            throw new IOException("Compressed output file was not created");
        }
    }

    private SuccessResponse createSuccessResponse(Path inputPath, Path outputPath) throws IOException {
        long originalSize = Files.size(inputPath);
        long compressedSize = Files.size(outputPath);
        double ratio = (1 - (double) compressedSize / originalSize) * 100;

        logger.info("Compression successful. Original: {} MB, Compressed: {} MB ({}% reduction)",
                originalSize / (1024 * 1024),
                compressedSize / (1024 * 1024),
                String.format("%.1f", ratio));

        return new SuccessResponse(
                "COMPLETED",
                "Video compression successful",
                outputPath.toString(),
                originalSize,
                compressedSize,
                100.0
        );
    }

    private int parseTimeToSeconds(String timeStr) {
        if (timeStr == null || "N/A".equals(timeStr)) {
            return 0;
        }

        try {
            // Handle simple seconds (like "123.45")
            if (!timeStr.contains(":")) {
                double seconds = Double.parseDouble(timeStr);
                return (int) Math.abs(seconds); // Return positive integer
            }

            // Split into parts (supports hh:mm:ss.SSS)
            String[] parts = timeStr.split(":");

            if (parts.length != 3 && parts.length != 2) {
                System.out.println("Unexpected time format: " + timeStr);
                return 0;
            }

            double hours = 0, minutes = 0, seconds = 0;

            if (parts.length == 3) {
                hours = Double.parseDouble(parts[0]);
                minutes = Double.parseDouble(parts[1]);
                seconds = Double.parseDouble(parts[2]);
            } else {
                minutes = Double.parseDouble(parts[0]);
                seconds = Double.parseDouble(parts[1]);
            }

            // Total seconds as double to handle fractional values
            double totalSeconds = hours * 3600 + minutes * 60 + seconds;

            // Return absolute value as integer
            return (int) Math.abs(totalSeconds);

        } catch (NumberFormatException e) {
            System.out.println("Failed to parse time: " + timeStr);
            return 0;
        }
    }

    private double getTotalVideoDuration(Path videoPath) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(
                "ffprobe",
                "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=nw=1:nk=1",
                videoPath.toString()
        );

        Process process = pb.start();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String durationLine = reader.readLine();
            if (durationLine == null || durationLine.isEmpty()) {
                throw new IOException("Could not determine video duration");
            }
            return Double.parseDouble(durationLine);
        } finally {
            process.waitFor();
        }
    }

    private void cleanUp(Path path) {
        try {
            if (path != null && Files.exists(path)) {
                Files.delete(path);
                logger.debug("Deleted temporary file: {}", path);
            }
        } catch (IOException e) {
            logger.warn("Failed to delete file {}: {}", path, e.getMessage());
        }
    }
}