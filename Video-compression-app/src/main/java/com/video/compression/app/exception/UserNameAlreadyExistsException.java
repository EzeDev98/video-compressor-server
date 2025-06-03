package com.video.compression.app.exception;

public class UserNameAlreadyExistsException extends IllegalArgumentException{
    public UserNameAlreadyExistsException(String message) {
        super(message);
    }
}
