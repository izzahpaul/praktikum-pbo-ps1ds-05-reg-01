package com.sakuraonsen.model;

/**
 * Pengguna resepsionis yang bertugas di meja depan hotel.
 */
public class Receptionist extends User {

    private String shiftLabel;

    public Receptionist(Long userId, String username, String passwordHash, String fullName, String shiftLabel) {
        super(userId, username, passwordHash, fullName);
        this.shiftLabel = (shiftLabel == null || shiftLabel.isBlank()) ? "Reguler" : shiftLabel.trim();
    }

    public Receptionist(Long userId, String username, String passwordHash, String fullName) {
        this(userId, username, passwordHash, fullName, "Reguler");
    }

    @Override
    public String getRole() {
        return "RECEPTIONIST";
    }

    @Override
    public java.util.Optional<Receptionist> toReceptionist() {
        return java.util.Optional.of(this);
    }

    public String getShiftLabel() {
        return shiftLabel;
    }

    public void setShiftLabel(String shiftLabel) {
        this.shiftLabel = (shiftLabel == null || shiftLabel.isBlank()) ? "Reguler" : shiftLabel.trim();
    }
}
