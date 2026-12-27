package com.sakuraonsen.model;

/**
 * Status fisik operasional kamar hotel.
 */
public enum RoomStatus {
    AVAILABLE("Tersedia", true),
    OCCUPIED("Terisi", true),
    CLEANING("Dibersihkan", true),
    MAINTENANCE("Perawatan", false);

    private final String displayName;
    private final boolean bookable;

    RoomStatus(String displayName, boolean bookable) {
        this.displayName = displayName;
        this.bookable = bookable;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Kamar MAINTENANCE tidak dapat dipesan sama sekali.
     */
    public boolean isBookable() {
        return bookable;
    }
}
