package com.example.project.exceptions;

public class ChatIsArchivedException extends RuntimeException {
    public ChatIsArchivedException(String message) {
        super(message);
    }
}
