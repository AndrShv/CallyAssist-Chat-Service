package com.example.project.exceptions;

public class RoleIsNotExistingException extends RuntimeException {
    public RoleIsNotExistingException(String message) {
        super(message);
    }
}
