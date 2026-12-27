package com.sakuraonsen.service;

import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class StandardRoomFactory implements RoomFactory {

    @Override
    public String getRoomType() {
        return "Standard";
    }

    @Override
    public Room create(String roomNumber, BigDecimal basePrice, int capacity, RoomStatus status,
                       Integer jumlahRuang, Boolean aksesLounge) {
        return new StandardRoom(null, roomNumber, basePrice, capacity, status);
    }
}
