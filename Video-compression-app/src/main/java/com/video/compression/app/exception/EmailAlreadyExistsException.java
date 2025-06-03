package com.video.compression.app.exception;

public class EmailAlreadyExistsException extends IllegalArgumentException{
    public EmailAlreadyExistsException(String message) {
        super(message);
    }
}
