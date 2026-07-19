package com.video.compression.app.exception;

public class DownloadFileNotFoundException extends RuntimeException {
    public DownloadFileNotFoundException(String message) {
        super(message);
    }
}