package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;
import org.springframework.stereotype.Component;

@Component
public class FasterUploadProfileStrategy implements CompressionProfileStrategy {

    @Override
    public CompressionProfile getProfile() {
        return CompressionProfile.FASTER_UPLOAD;
    }

    @Override
    public CompressionParameters getParameters() {
        return new CompressionParameters(28, "ultrafast", "libx264", "aac", "96k");
    }
}