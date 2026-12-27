package com.sakuraonsen.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Kamar tipe Deluxe dengan pemandangan taman dan fasilitas relaksasi tambahan.
 */
public class DeluxeRoom extends Room {

    private static final List<String> AMENITIES = List.of(
            "Tempat Tidur King",
            "Balkon Pemandangan Taman Sakura",
            "Bak Rendam Kayu Hinoki",
            "Yukata & Sandal Tradisional",
            "Mini Bar & Mesin Espresso",
            "Akses Onsen Umum"
    );

    public DeluxeRoom(Long roomId, String roomNumber, BigDecimal basePrice, int capacity, RoomStatus status) {
        super(roomId, roomNumber, basePrice, capacity, status);
    }

    @Override
    public String getRoomType() {
        return "Deluxe";
    }

    @Override
    public List<String> getAmenities() {
        return AMENITIES;
    }
}
