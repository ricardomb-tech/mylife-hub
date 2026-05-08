package com.rickmartinez.mylifehub.common.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(Long id) {
        super("Resource not found with id: " + id);
    }

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
