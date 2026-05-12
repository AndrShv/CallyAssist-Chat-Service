package com.example.project.exceptions;

public class NotFoundUserByIdException extends RuntimeException {
    public NotFoundUserByIdException(String message) {
        super(message);
    }
}
