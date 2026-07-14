package com.video.compression.app.compression.ffmpeg;

import com.video.compression.app.exception.CompressionProcessStartException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public class FfmpegProcessRunner {

    private static final Logger log = LoggerFactory.getLogger(FfmpegProcessRunner.class);

    public Process run(List<String> command) {
        try {
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.redirectErrorStream(true);
            log.info("Starting FFmpeg process");
            log.debug("FFmpeg command: {}", String.join(" ", command));
            return builder.start();
        } catch (IOException e) {
            throw new CompressionProcessStartException("Failed to start FFmpeg process", e);
        }
    }
}