package com.video.compression.app.exception;

public class InvalidDownloadRequestException extends RuntimeException {
    public InvalidDownloadRequestException(String message) {
        super(message);
    }
}