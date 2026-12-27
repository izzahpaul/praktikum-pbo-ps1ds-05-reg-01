package com.sakuraonsen.service;

/**
 * Exception untuk data yang tidak ditemukan (HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
