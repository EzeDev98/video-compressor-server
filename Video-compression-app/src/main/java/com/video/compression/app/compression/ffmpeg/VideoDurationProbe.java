package com.video.compression.app.compression.ffmpeg;

import com.video.compression.app.exception.VideoDurationProbeException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

@Component
public class VideoDurationProbe {

    public double getTotalVideoDuration(Path videoPath) throws InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(
                "ffprobe",
                "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=nw=1:nk=1",
                videoPath.toString()
        );

        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            throw new VideoDurationProbeException("Failed to start ffprobe process for: " + videoPath, e);
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String durationLine = reader.readLine();
            if (durationLine == null || durationLine.isEmpty()) {
                throw new VideoDurationProbeException("Could not determine video duration for: " + videoPath, null);
            }
            return Double.parseDouble(durationLine);
        } catch (IOException e) {
            throw new VideoDurationProbeException("Failed to read ffprobe output for: " + videoPath, e);
        } finally {
            process.waitFor();
        }
    }
}