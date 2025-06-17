package com.video.compression.app.exception;

import org.springframework.http.HttpStatus;

public class ActiveJobNotFoundException extends RuntimeException {
    private final HttpStatus status;
    public ActiveJobNotFoundException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
