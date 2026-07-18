package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FasterUploadProfileStrategyTest {

    private final FasterUploadProfileStrategy strategy = new FasterUploadProfileStrategy();

    @Test
    void shouldReturnFasterUploadProfile() {
        assertEquals(CompressionProfile.FASTER_UPLOAD, strategy.getProfile());
    }

    @Test
    void shouldReturnLowerCrfAndUltrafastPresetForSpeed() {
        CompressionParameters params = strategy.getParameters();

        assertEquals(28, params.crf());
        assertEquals("ultrafast", params.preset());
    }
}