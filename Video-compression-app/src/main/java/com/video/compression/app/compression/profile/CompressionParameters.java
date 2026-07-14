package com.video.compression.app.compression.profile;

public record CompressionParameters(
        int crf,
        String preset,
        String videoCodec,
        String audioCodec,
        String audioBitrate
) {
}