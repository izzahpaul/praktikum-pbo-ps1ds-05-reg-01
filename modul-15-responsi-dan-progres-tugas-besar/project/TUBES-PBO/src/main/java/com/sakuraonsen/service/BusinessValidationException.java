package com.sakuraonsen.service;

/**
 * Exception untuk pelanggaran aturan bisnis atau validasi input (HTTP 400).
 */
public class BusinessValidationException extends RuntimeException {
    public BusinessValidationException(String message) {
        super(message);
    }
}
