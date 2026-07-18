package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.exception.CompressionProfileNotConfiguredException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CompressionProfileRegistryTest {

    private CompressionProfileRegistry registry;

    @BeforeEach
    void setup() {
        List<CompressionProfileStrategy> strategies = List.of(
                new SmallerFileProfileStrategy(),
                new FasterUploadProfileStrategy(),
                new KeepQualityProfileStrategy()
        );

        registry = new CompressionProfileRegistry(strategies);
    }

    @ParameterizedTest
    @EnumSource(CompressionProfile.class)
    void shouldResolveParametersForEveryRegisteredProfile(CompressionProfile profile) {
        CompressionParameters params = registry.resolve(profile);

        assertEquals(profile, findStrategyFor(profile).getProfile());
        assertTrue(params.crf() > 0);
        assertTrue(params.preset() != null && !params.preset().isBlank());
    }

    @Test
    void shouldResolveCorrectCrfForSmallerFileSpecifically() {
        CompressionParameters params = registry.resolve(CompressionProfile.SMALLER_FILE);
        assertEquals(32, params.crf());
    }

    @Test
    void shouldThrowWhenNoStrategyIsRegisteredForAProfile() {
        CompressionProfileRegistry emptyRegistry = new CompressionProfileRegistry(List.of());
        assertThrows(CompressionProfileNotConfiguredException.class, ()-> emptyRegistry.resolve(CompressionProfile.KEEP_QUALITY));
    }

    private CompressionProfileStrategy findStrategyFor(CompressionProfile profile) {
        return switch (profile) {
            case SMALLER_FILE -> new SmallerFileProfileStrategy();
            case FASTER_UPLOAD -> new FasterUploadProfileStrategy();
            case KEEP_QUALITY -> new KeepQualityProfileStrategy();
        };
    }
}
