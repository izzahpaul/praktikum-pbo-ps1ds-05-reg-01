package com.sakuraonsen.service;

import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;

import java.math.BigDecimal;

/**
 * Kontrak factory polimorfik untuk membuat instance subtipe Room tanpa switch/instanceof di service.
 */
public interface RoomFactory {

    String getRoomType();

    Room create(String roomNumber, BigDecimal basePrice, int capacity, RoomStatus status,
                Integer jumlahRuang, Boolean aksesLounge);
}
