package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.RoomRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Pemeriksa ketersediaan kamar dengan pencegahan double booking dan pengecualian kamar perawatan.
 */
@Service
public class AvailabilityChecker {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public AvailabilityChecker(RoomRepository roomRepository, BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Memeriksa apakah kamar tersedia untuk rentang tanggal tertentu.
     * Hanya booking berstatus CONFIRMED/CHECKED_IN yang memblokir kamar; back-to-back diperbolehkan.
     */
    public boolean isRoomAvailable(Room room, DateRange requestedRange, String excludeBookingCode) {
        if (room == null || requestedRange == null) {
            return false;
        }
        if (!room.isBookable()) {
            return false;
        }
        List<Booking> bookings = bookingRepository.findByRoomId(room.getRoomId());
        for (Booking existing : bookings) {
            if (excludeBookingCode != null && excludeBookingCode.equals(existing.getBookingCode())) {
                continue;
            }
            if (!existing.getStatus().blocksRoom()) {
                continue;
            }
            if (existing.getDateRange().overlaps(requestedRange)) {
                return false;
            }
        }
        return true;
    }

    public List<Room> findAvailableRooms(DateRange requestedRange, int guests, String roomType) {
        if (requestedRange == null) {
            throw new BusinessValidationException("Rentang tanggal pencarian wajib diisi.");
        }
        if (guests < 1) {
            throw new BusinessValidationException("Jumlah tamu minimal 1 orang.");
        }
        return roomRepository.findAllSorted().stream()
                .filter(Room::isBookable)
                .filter(room -> room.canAccommodate(guests))
                .filter(room -> roomType == null || roomType.isBlank()
                        || room.getRoomType().equalsIgnoreCase(roomType.trim()))
                .filter(room -> isRoomAvailable(room, requestedRange, null))
                .toList();
    }
}
