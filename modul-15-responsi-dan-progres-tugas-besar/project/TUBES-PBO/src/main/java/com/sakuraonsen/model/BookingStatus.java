package com.sakuraonsen.model;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Status siklus hidup reservasi beserta aturan transisi yang diizinkan.
 */
public enum BookingStatus {
    CONFIRMED("Dikonfirmasi", true),
    CHECKED_IN("Menginap", true),
    CHECKED_OUT("Selesai", false),
    CANCELLED("Dibatalkan", false);

    private static final Map<BookingStatus, Set<BookingStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(BookingStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(CONFIRMED, EnumSet.of(CHECKED_IN, CANCELLED));
        ALLOWED_TRANSITIONS.put(CHECKED_IN, EnumSet.of(CHECKED_OUT));
        ALLOWED_TRANSITIONS.put(CHECKED_OUT, EnumSet.noneOf(BookingStatus.class));
        ALLOWED_TRANSITIONS.put(CANCELLED, EnumSet.noneOf(BookingStatus.class));
    }

    private final String displayName;
    private final boolean blocksRoom;

    BookingStatus(String displayName, boolean blocksRoom) {
        this.displayName = displayName;
        this.blocksRoom = blocksRoom;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Hanya status CONFIRMED dan CHECKED_IN yang memblokir ketersediaan kamar.
     */
    public boolean blocksRoom() {
        return blocksRoom;
    }

    public boolean isActiveOrUpcoming() {
        return blocksRoom;
    }

    public boolean canTransitionTo(BookingStatus target) {
        if (target == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }
}
