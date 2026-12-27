package com.sakuraonsen.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Kamar tipe Suite dengan ruang terpisah, onsen privat, dan opsi akses lounge.
 */
public class Suite extends Room {

    private int jumlahRuang;
    private boolean aksesLounge;

    public Suite(Long roomId, String roomNumber, BigDecimal basePrice, int capacity,
                 RoomStatus status, int jumlahRuang, boolean aksesLounge) {
        super(roomId, roomNumber, basePrice, capacity, status);
        setJumlahRuang(jumlahRuang);
        this.aksesLounge = aksesLounge;
    }

    @Override
    public String getRoomType() {
        return "Suite";
    }

    @Override
    public List<String> getAmenities() {
        List<String> amenities = new ArrayList<>();
        amenities.add("Ruang Tamu Terpisah (" + jumlahRuang + " ruang)");
        amenities.add("Kolam Onsen Privat Terbuka");
        amenities.add("Tempat Tidur Super King");
        amenities.add("Sarapan Kaiseki di Kamar");
        if (aksesLounge) {
            amenities.add("Akses Sakura Executive Lounge");
        }
        return Collections.unmodifiableList(amenities);
    }

    public int getJumlahRuang() {
        return jumlahRuang;
    }

    public final void setJumlahRuang(int jumlahRuang) {
        if (jumlahRuang < 1) {
            throw new IllegalArgumentException("Jumlah ruang Suite minimal 1.");
        }
        this.jumlahRuang = jumlahRuang;
    }

    public boolean isAksesLounge() {
        return aksesLounge;
    }

    public void setAksesLounge(boolean aksesLounge) {
        this.aksesLounge = aksesLounge;
    }

    @Override
    public void applyTypeAttributes(Integer jumlahRuang, Boolean aksesLounge) {
        if (jumlahRuang != null) {
            setJumlahRuang(jumlahRuang);
        }
        if (aksesLounge != null) {
            setAksesLounge(aksesLounge);
        }
    }

    @Override
    public Integer getJumlahRuangOrNull() {
        return jumlahRuang;
    }

    @Override
    public Boolean getAksesLoungeOrNull() {
        return aksesLounge;
    }
}
