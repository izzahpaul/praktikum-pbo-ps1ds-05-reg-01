package com.sakuraonsen.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Kamar tipe Standard untuk kebutuhan menginap nyaman dan efisien.
 */
public class StandardRoom extends Room {

    private static final List<String> AMENITIES = List.of(
            "Tempat Tidur Queen",
            "AC & Kontrol Suhu",
            "Wi-Fi Kecepatan Tinggi",
            "Akses Onsen Umum",
            "Set Teh Hijau & Ketel"
    );

    public StandardRoom(Long roomId, String roomNumber, BigDecimal basePrice, int capacity, RoomStatus status) {
        super(roomId, roomNumber, basePrice, capacity, status);
    }

    @Override
    public String getRoomType() {
        return "Standard";
    }

    @Override
    public List<String> getAmenities() {
        return AMENITIES;
    }
}
