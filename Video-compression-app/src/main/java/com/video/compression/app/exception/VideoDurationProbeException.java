package com.video.compression.app.exception;

public class VideoDurationProbeException extends RuntimeException {

    public VideoDurationProbeException(String message) {
        super(message);
    }

    public VideoDurationProbeException(String message, Throwable cause) {
        super(message, cause);
    }
}