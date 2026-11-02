package com.uade.tpo.repository;

public class RepositoryException extends RuntimeException {
    public RepositoryException(String message, Throwable cause) {
        super(cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                ? message
                : message + ": " + cause.getMessage(), cause);
    }

    public RepositoryException(String message) {
        super(message);
    }
}
