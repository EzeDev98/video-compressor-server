package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import org.springframework.stereotype.Component;

@Component
public class KeepQualityProfileStrategy implements CompressionProfileStrategy {

    @Override
    public CompressionProfile getProfile() {
        return CompressionProfile.KEEP_QUALITY;
    }

    @Override
    public CompressionParameters getParameters() {
        return new CompressionParameters(18, "slow", "libx264", "aac", "192k");
    }
}