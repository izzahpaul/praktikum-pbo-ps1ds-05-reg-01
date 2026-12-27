package com.sakuraonsen.repository;

import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Repository data kamar hotel.
 */
@Repository
public class RoomRepository extends InMemoryRepository<Room> {

    private final AtomicLong idGenerator = new AtomicLong(1);

    public RoomRepository() {
        super(room -> String.valueOf(room.getRoomId()));
    }

    @Override
    public Room save(Room room) {
        if (room.getRoomId() == null) {
            room.setRoomId(idGenerator.getAndIncrement());
        } else {
            idGenerator.updateAndGet(cur -> Math.max(cur, room.getRoomId() + 1));
        }
        return super.save(room);
    }

    public Optional<Room> findByRoomId(Long roomId) {
        return roomId == null ? Optional.empty() : findById(String.valueOf(roomId));
    }

    public Optional<Room> findByRoomNumber(String roomNumber) {
        if (roomNumber == null || roomNumber.isBlank()) {
            return Optional.empty();
        }
        String normalized = roomNumber.trim().toLowerCase();
        return findAll().stream()
                .filter(r -> r.getRoomNumber().toLowerCase().equals(normalized))
                .findFirst();
    }

    public List<Room> findAllSorted() {
        return findAll().stream()
                .sorted(Comparator.comparing(Room::getRoomNumber))
                .toList();
    }

    public List<Room> findByFilter(String type, RoomStatus status) {
        return findAllSorted().stream()
                .filter(r -> type == null || type.isBlank() || r.getRoomType().equalsIgnoreCase(type.trim()))
                .filter(r -> status == null || r.getStatus() == status)
                .toList();
    }
}
