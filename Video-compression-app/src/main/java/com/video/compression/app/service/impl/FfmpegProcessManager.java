package com.video.compression.app.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;

@Component
public class FfmpegProcessManager {

    private static final Logger logger = LoggerFactory.getLogger(FfmpegProcessManager.class);

    @Value("${compression.threads:0}")
    private int ffmpegThreads;

    @Value("${compression.crf:28}")
    private int crfValue;

    @Value("${compression.preset:medium}")
    private String presetValue;

    public Process startCompressionProcess(Path inputPath, Path outputPath) throws IOException {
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

    public double getTotalVideoDuration(Path videoPath) throws IOException, InterruptedException {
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
}
