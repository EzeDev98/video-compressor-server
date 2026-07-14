package com.video.compression.app.exception;

public class ActiveJobNotFoundException extends RuntimeException {

    public ActiveJobNotFoundException(String message) {
        super(message);
    }
}