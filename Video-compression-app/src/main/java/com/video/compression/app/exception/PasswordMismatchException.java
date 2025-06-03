package com.video.compression.app.exception;

public class PasswordMismatchException extends IllegalArgumentException{
    public PasswordMismatchException(String message) {
        super(message);
    }
}
