package com.example.project.exceptions;

public class ChatNotFoundByUserIdException extends RuntimeException {
    public ChatNotFoundByUserIdException(String message) {
        super(message);
    }
}
