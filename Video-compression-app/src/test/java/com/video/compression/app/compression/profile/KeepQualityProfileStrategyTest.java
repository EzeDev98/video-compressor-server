package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeepQualityProfileStrategyTest {

    private final KeepQualityProfileStrategy strategy = new KeepQualityProfileStrategy();

    @Test
    void shouldReturnKeepQualityProfile() {
        assertEquals(CompressionProfile.KEEP_QUALITY, strategy.getProfile());
    }

    @Test
    void shouldReturnLowCrfAndHigherAudioBitrateForQuality() {
        CompressionParameters params = strategy.getParameters();

        assertEquals(18, params.crf());
        assertEquals("slow", params.preset());
        assertEquals("192k", params.audioBitrate());
    }
}