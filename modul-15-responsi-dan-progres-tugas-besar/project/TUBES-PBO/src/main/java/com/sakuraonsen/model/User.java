package com.sakuraonsen.model;

/**
 * Kelas abstrak dasar pengguna sistem (disiapkan untuk perluasan peran di fase berikutnya).
 */
public abstract class User {

    private Long userId;
    private String username;
    private String passwordHash;
    private String fullName;

    protected User(Long userId, String username, String passwordHash, String fullName) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username wajib diisi.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash wajib diisi.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Nama lengkap wajib diisi.");
        }
        this.userId = userId;
        this.username = username.trim();
        this.passwordHash = passwordHash;
        this.fullName = fullName.trim();
    }

    public abstract String getRole();

    public java.util.Optional<Receptionist> toReceptionist() {
        return java.util.Optional.empty();
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Nama lengkap wajib diisi.");
        }
        this.fullName = fullName.trim();
    }
}
