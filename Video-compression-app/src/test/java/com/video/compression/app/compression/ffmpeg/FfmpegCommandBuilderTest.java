package com.video.compression.app.compression.ffmpeg;

import com.video.compression.app.compression.profile.CompressionProfileRegistry;
import com.video.compression.app.compression.profile.CompressionProfileStrategy;
import com.video.compression.app.compression.profile.FasterUploadProfileStrategy;
import com.video.compression.app.compression.profile.KeepQualityProfileStrategy;
import com.video.compression.app.compression.profile.SmallerFileProfileStrategy;
import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.enums.CompressionProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.List;

import static com.video.compression.app.enums.CompressionProfile.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FfmpegCommandBuilderTest {

    private CompressionProperties compressionProperties;
    private CompressionProfileRegistry profileRegistry;
    private FfmpegCommandBuilder commandBuilder;

    private final Path inputPath = Path.of("/tmp/input/video.mp4");
    private final Path outputPath = Path.of("/tmp/output/compressed_video.mp4");

    @BeforeEach
    void setUp() {
        compressionProperties = new CompressionProperties();
        compressionProperties.setThreads(0);

        List<CompressionProfileStrategy> strategies = List.of(
                new SmallerFileProfileStrategy(),
                new FasterUploadProfileStrategy(),
                new KeepQualityProfileStrategy()
        );
        profileRegistry = new CompressionProfileRegistry(strategies);

        commandBuilder = new FfmpegCommandBuilder(compressionProperties, profileRegistry);
    }

    private String valueAfterFlag(List<String> command, String flag) {
        int index = command.indexOf(flag);
        assertTrue(index >= 0, "Expected flag " + flag + " to be present in command: " + command);
        return command.get(index + 1);
    }

    @Test
    void shouldStartCommandWithFfmpegAndInputFlag() {
        List<String> command = commandBuilder.build(inputPath, outputPath, CompressionProfile.KEEP_QUALITY);

        assertEquals("ffmpeg", command.get(0));
        assertEquals(inputPath.toString(), valueAfterFlag(command, "-i"));
    }

    @Test
    void shouldIncludeOutputPathAndProgressPipeAtTheEnd() {
        List<String> command = commandBuilder.build(inputPath, outputPath, CompressionProfile.KEEP_QUALITY);

        assertEquals(outputPath.toString(), valueAfterFlag(command, "-y"));
        assertEquals("pipe:1", valueAfterFlag(command, "-progress"));
    }

    @Test
    void shouldUseAutoThreadsWhenConfiguredThreadsIsZero() {
        compressionProperties.setThreads(0);

        List<String> command = commandBuilder.build(inputPath, outputPath, CompressionProfile.KEEP_QUALITY);

        assertEquals("auto", valueAfterFlag(command, "-threads"));
    }

    @Test
    void shouldUseConfiguredThreadCountWhenGreaterThanZero() {
        compressionProperties.setThreads(4);

        List<String> command = commandBuilder.build(inputPath, outputPath, CompressionProfile.KEEP_QUALITY);

        assertEquals("4", valueAfterFlag(command, "-threads"));
    }

    @ParameterizedTest
    @EnumSource(CompressionProfile.class)
    void shouldApplyTheCorrectCrfPresetAndAudioBitrateForEachProfile(CompressionProfile profile) {
        List<String> command = commandBuilder.build(inputPath, outputPath, profile);

        String crf = valueAfterFlag(command, "-crf");
        String preset = valueAfterFlag(command, "-preset");
        String audioBitrate = valueAfterFlag(command, "-b:a");

        switch (profile) {
            case SMALLER_FILE -> {
                assertEquals("32", crf);
                assertEquals("slow", preset);
                assertEquals("96k", audioBitrate);
            }
            case FASTER_UPLOAD -> {
                assertEquals("28", crf);
                assertEquals("ultrafast", preset);
                assertEquals("96k", audioBitrate);
            }
            case KEEP_QUALITY -> {
                assertEquals("18", crf);
                assertEquals("slow", preset);
                assertEquals("192k", audioBitrate);
            }
        }
    }

    @Test
    void shouldAlwaysUseLibx264VideoCodecAndAacAudioCodec() {
        List<String> command = commandBuilder.build(inputPath, outputPath, CompressionProfile.SMALLER_FILE);

        assertEquals("libx264", valueAfterFlag(command, "-vcodec"));
        assertEquals("aac", valueAfterFlag(command, "-acodec"));
    }
}