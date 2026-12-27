package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.RoomRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Layanan manajemen kamar: daftar, tambah, ubah, ubah status, dan validasi penghapusan.
 */
@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final Map<String, RoomFactory> roomFactories;

    public RoomService(RoomRepository roomRepository,
                       BookingRepository bookingRepository,
                       List<RoomFactory> factories) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.roomFactories = factories.stream()
                .collect(Collectors.toMap(f -> f.getRoomType().toUpperCase(), Function.identity()));
    }

    public List<Room> listRooms(String type, RoomStatus status) {
        return roomRepository.findByFilter(type, status);
    }

    public List<String> getSupportedRoomTypes() {
        return roomFactories.values().stream()
                .map(RoomFactory::getRoomType)
                .sorted()
                .toList();
    }

    public Room getRoomById(Long roomId) {
        return roomRepository.findByRoomId(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Kamar dengan ID " + roomId + " tidak ditemukan."));
    }

    public Room createRoom(String roomType, String roomNumber, BigDecimal basePrice,
                           int capacity, Integer jumlahRuang, Boolean aksesLounge) {
        if (roomType == null || roomType.isBlank()) {
            throw new BusinessValidationException("Tipe kamar wajib dipilih.");
        }
        RoomFactory factory = roomFactories.get(roomType.trim().toUpperCase());
        if (factory == null) {
            throw new BusinessValidationException("Tipe kamar tidak dikenal: " + roomType);
        }
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new BusinessValidationException("Nomor kamar wajib diisi.");
        }
        if (roomRepository.findByRoomNumber(roomNumber).isPresent()) {
            throw new ConflictException("Nomor kamar " + roomNumber.trim() + " sudah terdaftar.");
        }
        try {
            Room room = factory.create(roomNumber, basePrice, capacity, RoomStatus.AVAILABLE, jumlahRuang, aksesLounge);
            return roomRepository.save(room);
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }
    }

    public Room updateRoom(Long roomId, String roomNumber, BigDecimal basePrice,
                           int capacity, Integer jumlahRuang, Boolean aksesLounge) {
        Room room = getRoomById(roomId);
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new BusinessValidationException("Nomor kamar wajib diisi.");
        }
        roomRepository.findByRoomNumber(roomNumber)
                .filter(existing -> !existing.getRoomId().equals(roomId))
                .ifPresent(existing -> {
                    throw new ConflictException("Nomor kamar " + roomNumber.trim() + " sudah digunakan kamar lain.");
                });
        try {
            room.updateDetails(roomNumber, basePrice, capacity);
            room.applyTypeAttributes(jumlahRuang, aksesLounge);
            return roomRepository.save(room);
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }
    }

    public Room changeStatus(Long roomId, RoomStatus newStatus) {
        if (newStatus == null) {
            throw new BusinessValidationException("Status kamar baru wajib ditentukan.");
        }
        Room room = getRoomById(roomId);
        boolean hasCheckedIn = bookingRepository.findByRoomId(roomId).stream()
                .anyMatch(b -> b.getStatus() == BookingStatus.CHECKED_IN);
        if (hasCheckedIn && newStatus != RoomStatus.OCCUPIED) {
            throw new ConflictException("Kamar " + room.getRoomNumber()
                    + " sedang ditempati tamu (CHECKED_IN). Lakukan check-out terlebih dahulu.");
        }
        if (!hasCheckedIn && newStatus == RoomStatus.OCCUPIED) {
            throw new BusinessValidationException("Status OCCUPIED hanya diatur melalui proses check-in tamu.");
        }
        room.changeStatus(newStatus);
        return roomRepository.save(room);
    }

    public void updateBasePrices(BigDecimal standardBasePrice, BigDecimal deluxeBasePrice,
                                 BigDecimal suiteBasePrice) {
        for (Room room : roomRepository.findAllSorted()) {
            BigDecimal newPrice = switch (room.getRoomType()) {
                case "Standard" -> standardBasePrice;
                case "Deluxe" -> deluxeBasePrice;
                case "Suite" -> suiteBasePrice;
                default -> throw new BusinessValidationException("Tipe kamar tidak dikenal: " + room.getRoomType());
            };
            room.setBasePrice(newPrice);
            roomRepository.save(room);
        }
    }

    public void deleteRoom(Long roomId) {
        Room room = getRoomById(roomId);
        List<Booking> bookings = bookingRepository.findByRoomId(roomId);
        boolean hasActiveOrUpcoming = bookings.stream().anyMatch(b -> b.getStatus().isActiveOrUpcoming());
        if (hasActiveOrUpcoming) {
            throw new ConflictException("Kamar " + room.getRoomNumber()
                    + " tidak dapat dihapus karena masih memiliki reservasi aktif atau mendatang.");
        }
        roomRepository.deleteById(String.valueOf(room.getRoomId()));
    }
}
