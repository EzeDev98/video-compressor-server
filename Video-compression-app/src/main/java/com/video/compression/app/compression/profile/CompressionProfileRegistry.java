package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.exception.CompressionProfileNotConfiguredException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class CompressionProfileRegistry {

    private final Map<CompressionProfile, CompressionProfileStrategy> strategiesByProfile;

    public CompressionProfileRegistry(List<CompressionProfileStrategy> strategies) {
        this.strategiesByProfile = strategies.stream()
                .collect(Collectors.toMap(CompressionProfileStrategy::getProfile, Function.identity()));
    }

    public CompressionParameters resolve(CompressionProfile profile) {
        CompressionProfileStrategy strategy = strategiesByProfile.get(profile);
        if (strategy == null) {
            throw new CompressionProfileNotConfiguredException("No compression strategy registered for profile: " + profile);
        }
        return strategy.getParameters();
    }
}