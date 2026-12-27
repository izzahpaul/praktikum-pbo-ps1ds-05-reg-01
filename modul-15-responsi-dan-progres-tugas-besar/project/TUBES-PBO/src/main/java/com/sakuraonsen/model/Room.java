package com.sakuraonsen.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Kelas abstrak kamar hotel yang menerapkan enkapsulasi dan polimorfisme tipe kamar.
 */
public abstract class Room {

    private Long roomId;
    private String roomNumber;
    private BigDecimal basePrice;
    private int capacity;
    private RoomStatus status;

    protected Room(Long roomId, String roomNumber, BigDecimal basePrice, int capacity, RoomStatus status) {
        this.roomId = roomId;
        setRoomNumber(roomNumber);
        setBasePrice(basePrice);
        setCapacity(capacity);
        setStatus(status != null ? status : RoomStatus.AVAILABLE);
    }

    public abstract String getRoomType();

    public abstract List<String> getAmenities();

    public boolean isBookable() {
        return status.isBookable();
    }

    public boolean canAccommodate(int guests) {
        return guests >= 1 && guests <= capacity;
    }

    public void updateDetails(String roomNumber, BigDecimal basePrice, int capacity) {
        setRoomNumber(roomNumber);
        setBasePrice(basePrice);
        setCapacity(capacity);
    }

    /**
     * Hook polimorfik untuk atribut khusus subtipe kamar (misalnya Suite).
     */
    public void applyTypeAttributes(Integer jumlahRuang, Boolean aksesLounge) {
        // Default tanpa atribut tambahan pada kamar reguler
    }

    public Integer getJumlahRuangOrNull() {
        return null;
    }

    public Boolean getAksesLoungeOrNull() {
        return null;
    }

    public void changeStatus(RoomStatus newStatus) {
        setStatus(newStatus);
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public final void setRoomNumber(String roomNumber) {
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Nomor kamar wajib diisi.");
        }
        this.roomNumber = roomNumber.trim();
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public final void setBasePrice(BigDecimal basePrice) {
        if (basePrice == null || basePrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Harga dasar kamar tidak boleh negatif.");
        }
        this.basePrice = basePrice.setScale(0, RoundingMode.HALF_UP);
    }

    public int getCapacity() {
        return capacity;
    }

    public final void setCapacity(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Kapasitas kamar minimal 1 tamu.");
        }
        this.capacity = capacity;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public final void setStatus(RoomStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status kamar tidak boleh kosong.");
        }
        this.status = status;
    }
}
