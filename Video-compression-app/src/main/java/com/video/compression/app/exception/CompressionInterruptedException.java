package com.video.compression.app.exception;

public class CompressionInterruptedException extends RuntimeException {
    public CompressionInterruptedException(String message, Throwable cause) {
        super(message, cause);
    }
}