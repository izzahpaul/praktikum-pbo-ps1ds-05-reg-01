package com.sakuraonsen.service;

import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.Suite;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class SuiteRoomFactory implements RoomFactory {

    @Override
    public String getRoomType() {
        return "Suite";
    }

    @Override
    public Room create(String roomNumber, BigDecimal basePrice, int capacity, RoomStatus status,
                       Integer jumlahRuang, Boolean aksesLounge) {
        int rooms = (jumlahRuang != null) ? jumlahRuang : 2;
        boolean lounge = (aksesLounge != null) ? aksesLounge : true;
        return new Suite(null, roomNumber, basePrice, capacity, status, rooms, lounge);
    }
}
