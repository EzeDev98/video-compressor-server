package com.video.compression.app.compression.ffmpeg;

import com.video.compression.app.compression.profile.CompressionParameters;
import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.compression.profile.CompressionProfileRegistry;
import com.video.compression.app.config.CompressionProperties;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class FfmpegCommandBuilder {

    private final CompressionProperties compressionProperties;
    private final CompressionProfileRegistry profileRegistry;

    public FfmpegCommandBuilder(CompressionProperties compressionProperties, CompressionProfileRegistry profileRegistry) {
        this.compressionProperties = compressionProperties;
        this.profileRegistry = profileRegistry;
    }

    public List<String> build(Path inputPath, Path outputPath, CompressionProfile profile) {
        CompressionParameters params = profileRegistry.resolve(profile);
        int threads = compressionProperties.getThreads();

        List<String> command = new ArrayList<>();
        command.add("ffmpeg");
        command.add("-i");
        command.add(inputPath.toString());
        command.add("-vcodec");
        command.add(params.videoCodec());
        command.add("-crf");
        command.add(String.valueOf(params.crf()));
        command.add("-preset");
        command.add(params.preset());
        command.add("-acodec");
        command.add(params.audioCodec());
        command.add("-b:a");
        command.add(params.audioBitrate());
        command.add("-movflags");
        command.add("+faststart");
        command.add("-threads");
        command.add(threads > 0 ? String.valueOf(threads) : "auto");
        command.add("-max_muxing_queue_size");
        command.add("1024");
        command.add("-y");
        command.add(outputPath.toString());
        command.add("-progress");
        command.add("pipe:1");

        return command;
    }
}