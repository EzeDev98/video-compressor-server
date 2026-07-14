package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import org.springframework.stereotype.Component;

@Component
public class SmallerFileProfileStrategy implements CompressionProfileStrategy {

    @Override
    public CompressionProfile getProfile() {
        return CompressionProfile.SMALLER_FILE;
    }

    @Override
    public CompressionParameters getParameters() {
        return new CompressionParameters(32, "slow", "libx264", "aac", "96k");
    }
}