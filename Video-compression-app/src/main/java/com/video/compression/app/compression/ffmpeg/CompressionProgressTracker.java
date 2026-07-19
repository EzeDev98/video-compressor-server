package com.video.compression.app.compression.ffmpeg;

import com.video.compression.app.constant.CompressionMessages;
import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class CompressionProgressTracker {

    private static final Logger log = LoggerFactory.getLogger(CompressionProgressTracker.class);
    private final WebSocketService webSocketService;
    private final FfmpegTimeCodeParser timeCodeParser;

    public CompressionProgressTracker(WebSocketService webSocketService, FfmpegTimeCodeParser timeCodeParser) {
        this.webSocketService = webSocketService;
        this.timeCodeParser = timeCodeParser;
    }

    public Thread trackCompressionProgress(Process process, double totalDuration, AtomicReference<Double> progress, String filename, String jobId) {
        Thread progressTracker = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("out_time=")) {
                        double currentTime = timeCodeParser.parseTimeToSeconds(line.replace("out_time=", "").trim());
                        double percent = Math.min((currentTime / totalDuration) * 100, 99.9);
                        progress.set(percent);
                        log.debug("Compression progress: {}%", String.format("%.1f", percent));

                        CompressionProgress progressUpdate = new CompressionProgress(filename, percent, CompressionMessages.COMPRESSING, jobId, null);
                        webSocketService.sendProgressUpdate(progressUpdate);
                    }
                }
                CompressionProgress progressUpdate = new CompressionProgress(filename, 100.0, CompressionMessages.COMPRESSION_COMPLETE, jobId, null);
                webSocketService.sendProgressUpdate(progressUpdate);
            } catch (IOException e) {
                log.warn("Error reading FFmpeg output", e);
            }
        });
        progressTracker.start();
        return progressTracker;
    }
}
