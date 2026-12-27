package com.sakuraonsen.service;

import com.sakuraonsen.model.DeluxeRoom;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DeluxeRoomFactory implements RoomFactory {

    @Override
    public String getRoomType() {
        return "Deluxe";
    }

    @Override
    public Room create(String roomNumber, BigDecimal basePrice, int capacity, RoomStatus status,
                       Integer jumlahRuang, Boolean aksesLounge) {
        return new DeluxeRoom(null, roomNumber, basePrice, capacity, status);
    }
}
