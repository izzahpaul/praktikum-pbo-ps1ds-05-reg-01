package com.sakuraonsen.web.dto;

import com.sakuraonsen.model.Room;

import java.math.BigDecimal;
import java.util.List;

public record RoomDto(
        Long roomId,
        String roomNumber,
        String roomType,
        BigDecimal basePrice,
        int capacity,
        String status,
        String statusDisplay,
        boolean bookable,
        List<String> amenities
) {
    public static RoomDto from(Room room) {
        return new RoomDto(
                room.getRoomId(),
                room.getRoomNumber(),
                room.getRoomType(),
                room.getBasePrice(),
                room.getCapacity(),
                room.getStatus().name(),
                room.getStatus().getDisplayName(),
                room.isBookable(),
                room.getAmenities()
        );
    }
}
