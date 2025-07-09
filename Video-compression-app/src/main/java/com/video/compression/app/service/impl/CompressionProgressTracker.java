package com.video.compression.app.service.impl;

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

    private static final Logger logger = LoggerFactory.getLogger(CompressionProgressTracker.class);
    private final WebSocketService webSocketService;

    public CompressionProgressTracker(WebSocketService webSocketService) {
        this.webSocketService = webSocketService;
    }

    public Thread trackCompressionProgress(Process process, double totalDuration,
                                            AtomicReference<Double> progress,
                                            String filename, String jobId) {
        Thread progressTracker = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("out_time=")) {
                        double currentTime = parseTimeToSeconds
                                (line.replace("out_time=", "").trim());
                        double percent = Math.min((currentTime / totalDuration) * 100, 99.9);
                        progress.set(percent);
                        logger.debug("Compression progress: {}%", String.format("%.1f", percent));

                        // Send progress update
                        CompressionProgress progressUpdate =
                                new CompressionProgress(filename, percent, "Compressing...", jobId);
                        webSocketService.sendProgressUpdate(progressUpdate);
                    }
                }
                // Send completion message
                CompressionProgress progressUpdate = new CompressionProgress
                        (filename, 100.0, "Compression complete", jobId);
                webSocketService.sendProgressUpdate(progressUpdate);
            } catch (IOException e) {
                logger.warn("Error reading FFmpeg output", e);
            }
        });
        progressTracker.start();
        return progressTracker;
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
}
