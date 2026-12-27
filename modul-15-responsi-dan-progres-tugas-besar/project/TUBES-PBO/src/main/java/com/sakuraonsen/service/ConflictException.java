package com.sakuraonsen.service;

/**
 * Exception untuk bentrok jadwal, duplikasi identitas unik, atau penghapusan entitas terikat (HTTP 409).
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
