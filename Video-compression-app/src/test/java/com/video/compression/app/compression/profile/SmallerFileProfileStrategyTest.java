package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SmallerFileProfileStrategyTest {

    private final SmallerFileProfileStrategy strategy = new SmallerFileProfileStrategy();

    @Test
    void shouldReturnSmallerFileProfile() {
        assertEquals(CompressionProfile.SMALLER_FILE, strategy.getProfile());
    }

    @Test
    void shouldReturnHighCrfAndSlowPresetForMaximumCompression() {
        CompressionParameters params = strategy.getParameters();
        assertEquals(32, params.crf());
        assertEquals("slow", params.preset());
        assertEquals("libx264", params.videoCodec());
        assertEquals("aac", params.audioCodec());
        assertEquals("96k", params.audioBitrate());
    }
}
