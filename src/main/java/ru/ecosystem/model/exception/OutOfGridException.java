package ru.ecosystem.model.exception;

public class OutOfGridException extends RuntimeException {
    public OutOfGridException(String message) {
        super(message);
    }
}