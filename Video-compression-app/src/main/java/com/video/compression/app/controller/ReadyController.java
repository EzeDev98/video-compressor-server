package com.video.compression.app.controller;

import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.storage.PathResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * Wake-up and readiness checks used by the client while the free-tier server wakes up.
 * The readiness check answers 200 only when the output folder is writable and FFmpeg starts,
 * so "ready" means a compression request will work. Otherwise it answers 503 with the state of each service.
 * Both endpoints only run when someone calls them and are never scheduled.
 */
@RequiredArgsConstructor
@RequestMapping("${app.title}")
@RestController
public class ReadyController {

    private static final long CHECK_TIMEOUT_SECONDS = 4;
    private static final long FFMPEG_TIMEOUT_SECONDS = 3;
    private static final String UP = "UP";
    private static final String DOWN = "DOWN";

    private final CompressionProperties compressionProperties;
    private final PathResolver pathResolver;

    // FFmpeg does not disappear while the server runs, so it is only started until it has worked once.
    private volatile boolean ffmpegSeenWorking;

    @GetMapping("/keep-alive")
    public ResponseEntity<String> keepAlive() {
        return ResponseEntity.ok("OK");
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> ready() {
        // The checks run side by side so a slow one does not add to the other's time.
        CompletableFuture<String> storage = check(this::outputFolderIsWritable);
        CompletableFuture<String> ffmpeg = check(this::ffmpegStarts);

        Map<String, String> services = new LinkedHashMap<>();
        services.put("storage", storage.join());
        services.put("ffmpeg", ffmpeg.join());

        boolean up = services.values().stream().allMatch(UP::equals);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", up ? UP : DOWN);
        body.put("services", services);

        return ResponseEntity
                .status(up ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .cacheControl(CacheControl.noStore())
                .body(body);
    }

    private CompletableFuture<String> check(BooleanSupplier probe) {
        return CompletableFuture.supplyAsync(() -> probe.getAsBoolean() ? UP : DOWN)
                .completeOnTimeout(DOWN, CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .exceptionally(error -> DOWN);
    }

    private boolean outputFolderIsWritable() {
        Path outputFolder = pathResolver.prepareOutputDirectory(compressionProperties.getOutputFolder());
        return Files.isWritable(outputFolder);
    }

    private boolean ffmpegStarts() {
        if (ffmpegSeenWorking) {
            return true;
        }
        Process process = null;
        try {
            process = new ProcessBuilder("ffmpeg", "-version")
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            boolean finished = process.waitFor(FFMPEG_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            ffmpegSeenWorking = finished && process.exitValue() == 0;
            return ffmpegSeenWorking;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }
}
