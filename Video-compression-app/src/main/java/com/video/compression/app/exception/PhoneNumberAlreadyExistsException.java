package com.video.compression.app.exception;

public class PhoneNumberAlreadyExistsException extends IllegalArgumentException{
    public PhoneNumberAlreadyExistsException(String message) {
        super(message);
    }
}
