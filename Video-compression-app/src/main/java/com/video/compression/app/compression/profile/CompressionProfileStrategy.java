package com.video.compression.app.compression.profile;

import com.video.compression.app.enums.CompressionProfile;

public interface CompressionProfileStrategy {
    CompressionProfile getProfile();
    CompressionParameters getParameters();
}