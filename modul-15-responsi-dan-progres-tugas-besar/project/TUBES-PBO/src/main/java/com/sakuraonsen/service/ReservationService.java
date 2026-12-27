package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.CodeGenerator;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.pricing.NightlyPrice;
import com.sakuraonsen.pricing.PricingStrategy;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.CustomerRepository;
import com.sakuraonsen.repository.RoomRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Layanan utama reservasi: ketersediaan, quote harga, buat/ubah/batal, check-in, check-out, dan dashboard.
 */
@Service
public class ReservationService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final CustomerRepository customerRepository;
    private final AvailabilityChecker availabilityChecker;
    private final RoomPricingCalculator pricingCalculator;
    private final Map<String, PricingStrategy> pricingStrategies;
    private final Clock clock;

    public ReservationService(BookingRepository bookingRepository,
                              RoomRepository roomRepository,
                              CustomerRepository customerRepository,
                              AvailabilityChecker availabilityChecker,
                              RoomPricingCalculator pricingCalculator,
                              List<PricingStrategy> strategies,
                              Clock clock) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.customerRepository = customerRepository;
        this.availabilityChecker = availabilityChecker;
        this.pricingCalculator = pricingCalculator;
        this.pricingStrategies = strategies.stream()
                .collect(Collectors.toMap(s -> s.getCode().toUpperCase(), Function.identity()));
        this.clock = clock;
    }

    public List<PricingStrategy> getAvailableStrategies() {
        return pricingStrategies.values().stream()
                .sorted(Comparator.comparing(PricingStrategy::getCode))
                .toList();
    }

    public PricingStrategy resolveStrategy(String strategyCode) {
        String code = (strategyCode == null || strategyCode.isBlank()) ? "REGULAR" : strategyCode.trim().toUpperCase();
        PricingStrategy strategy = pricingStrategies.get(code);
        if (strategy == null) {
            throw new BusinessValidationException("Strategi harga tidak dikenal: " + strategyCode);
        }
        return strategy;
    }

    public QuoteResult quotePrice(Long roomId, LocalDate checkIn, LocalDate checkOut, String strategyCode) {
        return quotePrice(roomId, checkIn, checkOut, strategyCode, BigDecimal.ZERO);
    }

    public QuoteResult quotePrice(Long roomId, LocalDate checkIn, LocalDate checkOut, String strategyCode,
                                  BigDecimal discountPercent) {
        DateRange dateRange = validateNewDateRange(checkIn, checkOut);
        Room room = roomRepository.findByRoomId(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Kamar dengan ID " + roomId + " tidak ditemukan."));
        if (!room.isBookable()) {
            throw new ConflictException("Kamar " + room.getRoomNumber() + " sedang dalam perawatan.");
        }
        PricingStrategy strategy = resolveStrategy(strategyCode);
        BigDecimal discount = validateDiscount(discountPercent);
        List<NightlyPrice> breakdown = pricingCalculator.calculateBreakdown(room, dateRange, discount);
        BigDecimal total = breakdown.stream().map(NightlyPrice::finalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new QuoteResult(room, dateRange, strategy, breakdown, total, discount);
    }

    public List<Room> findAvailableRooms(LocalDate checkIn, LocalDate checkOut, int guests, String roomType) {
        DateRange range = validateNewDateRange(checkIn, checkOut);
        return availabilityChecker.findAvailableRooms(range, guests, roomType);
    }

    public Booking createBooking(Long customerId, Long roomId, LocalDate checkIn, LocalDate checkOut,
                                 int guests, String strategyCode, Receptionist receptionist) {
        return createBooking(customerId, roomId, checkIn, checkOut, guests, strategyCode,
                BigDecimal.ZERO, receptionist);
    }

    public Booking createBooking(Long customerId, Long roomId, LocalDate checkIn, LocalDate checkOut,
                                 int guests, String strategyCode, BigDecimal discountPercent,
                                 Receptionist receptionist) {
        DateRange dateRange = validateNewDateRange(checkIn, checkOut);
        if (receptionist == null) {
            throw new BusinessValidationException("Petugas pembuat reservasi wajib terautentikasi.");
        }
        Customer customer = customerRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Tamu dengan ID " + customerId + " tidak ditemukan."));
        Room room = roomRepository.findByRoomId(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Kamar dengan ID " + roomId + " tidak ditemukan."));
        if (!room.isBookable()) {
            throw new ConflictException("Kamar " + room.getRoomNumber() + " sedang dalam perawatan dan tidak dapat dipesan.");
        }
        if (!room.canAccommodate(guests)) {
            throw new BusinessValidationException("Jumlah tamu (" + guests + ") melebihi kapasitas kamar "
                    + room.getRoomNumber() + " (maks " + room.getCapacity() + ").");
        }
        if (!availabilityChecker.isRoomAvailable(room, dateRange, null)) {
            throw new ConflictException("Kamar " + room.getRoomNumber() + " sudah dipesan pada "
                    + checkIn + " s/d " + checkOut + ". Pilih tanggal atau kamar lain.");
        }

        PricingStrategy strategy = resolveStrategy(strategyCode);
        BigDecimal discount = validateDiscount(discountPercent);
        List<NightlyPrice> breakdown = pricingCalculator.calculateBreakdown(room, dateRange, discount);
        String code = CodeGenerator.nextBookingCode(LocalDate.now(clock));
        Booking booking = new Booking(code, customer, room, dateRange, guests, strategy,
                receptionist, LocalDateTime.now(clock), discount, breakdown);
        customer.addBooking(booking);
        return bookingRepository.save(booking);
    }

    public Booking updateBooking(String bookingCode, Long newRoomId, LocalDate newCheckIn, LocalDate newCheckOut,
                                 int newGuests, String newStrategyCode) {
        Booking existing = getBookingByCode(bookingCode);
        return updateBooking(bookingCode, newRoomId, newCheckIn, newCheckOut, newGuests,
                newStrategyCode, existing.getDiscountPercent());
    }

    public Booking updateBooking(String bookingCode, Long newRoomId, LocalDate newCheckIn, LocalDate newCheckOut,
                                 int newGuests, String newStrategyCode, BigDecimal discountPercent) {
        Booking booking = getBookingByCode(bookingCode);
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessValidationException("Hanya reservasi berstatus CONFIRMED yang dapat diubah.");
        }
        DateRange newRange = validateNewDateRange(newCheckIn, newCheckOut);
        Room newRoom = roomRepository.findByRoomId(newRoomId)
                .orElseThrow(() -> new ResourceNotFoundException("Kamar dengan ID " + newRoomId + " tidak ditemukan."));
        if (!newRoom.isBookable()) {
            throw new ConflictException("Kamar " + newRoom.getRoomNumber() + " sedang dalam perawatan.");
        }
        if (!newRoom.canAccommodate(newGuests)) {
            throw new BusinessValidationException("Jumlah tamu (" + newGuests + ") melebihi kapasitas kamar "
                    + newRoom.getRoomNumber() + ".");
        }
        if (!availabilityChecker.isRoomAvailable(newRoom, newRange, booking.getBookingCode())) {
            throw new ConflictException("Kamar " + newRoom.getRoomNumber() + " sudah dipesan pada tanggal tersebut.");
        }
        PricingStrategy newStrategy = resolveStrategy(newStrategyCode);
        BigDecimal discount = validateDiscount(discountPercent);
        List<NightlyPrice> breakdown = pricingCalculator.calculateBreakdown(newRoom, newRange, discount);
        booking.reschedule(newRoom, newRange, newGuests, newStrategy, discount, breakdown);
        return bookingRepository.save(booking);
    }

    public Booking cancelBooking(String bookingCode, String reason) {
        Booking booking = getBookingByCode(bookingCode);
        try {
            booking.cancel(reason);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }
        return bookingRepository.save(booking);
    }

    public Booking checkIn(String bookingCode) {
        Booking booking = getBookingByCode(bookingCode);
        try {
            booking.checkIn(LocalDate.now(clock));
        } catch (IllegalStateException ex) {
            if (booking.getRoom().getStatus() == RoomStatus.OCCUPIED) {
                throw new ConflictException(ex.getMessage());
            }
            throw new BusinessValidationException(ex.getMessage());
        }
        roomRepository.save(booking.getRoom());
        return bookingRepository.save(booking);
    }

    public Booking checkOut(String bookingCode, boolean confirmUnpaid) {
        Booking booking = getBookingByCode(bookingCode);
        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new BusinessValidationException("Check-out hanya dapat dilakukan pada reservasi berstatus CHECKED_IN.");
        }
        BigDecimal remaining = booking.getRemainingBalance();
        if (remaining.compareTo(BigDecimal.ZERO) > 0 && !confirmUnpaid) {
            throw new BusinessValidationException("Masih ada sisa tagihan sebesar Rp "
                    + remaining.toPlainString() + ". Lunasi atau beri konfirmasi eksplisit.");
        }
        booking.checkOut();
        roomRepository.save(booking.getRoom());
        return bookingRepository.save(booking);
    }

    public Booking getBookingByCode(String bookingCode) {
        return bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new ResourceNotFoundException("Reservasi dengan kode " + bookingCode + " tidak ditemukan."));
    }

    public List<Booking> searchBookings(BookingStatus status, LocalDate from, LocalDate to, String query) {
        return bookingRepository.search(status, from, to, query);
    }

    public DashboardSummary getDashboardToday() {
        LocalDate today = LocalDate.now(clock);
        List<Booking> allBookings = bookingRepository.findAll();
        List<Room> allRooms = roomRepository.findAllSorted();

        List<Booking> arrivalsToday = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CONFIRMED && b.getCheckIn().equals(today))
                .sorted(Comparator.comparing(b -> b.getRoom().getRoomNumber()))
                .toList();

        List<Booking> departuresToday = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CHECKED_IN && b.getCheckOut().equals(today))
                .sorted(Comparator.comparing(b -> b.getRoom().getRoomNumber()))
                .toList();

        List<Booking> stayingGuests = allBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.CHECKED_IN)
                .sorted(Comparator.comparing(b -> b.getRoom().getRoomNumber()))
                .toList();

        int availableCount = (int) allRooms.stream().filter(r -> r.getStatus() == RoomStatus.AVAILABLE).count();
        int bookableCount = (int) allRooms.stream().filter(Room::isBookable).count();
        int occupiedCount = (int) allRooms.stream().filter(r -> r.getStatus() == RoomStatus.OCCUPIED).count();
        double occupancyPercent = bookableCount == 0
                ? 0.0
                : Math.round((occupiedCount * 10000.0) / bookableCount) / 100.0;

        return new DashboardSummary(
                today,
                arrivalsToday.size(),
                departuresToday.size(),
                stayingGuests.size(),
                availableCount,
                bookableCount,
                occupiedCount,
                occupancyPercent,
                arrivalsToday,
                departuresToday,
                stayingGuests
        );
    }

    private DateRange validateNewDateRange(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new BusinessValidationException("Tanggal check-in dan check-out wajib diisi.");
        }
        LocalDate today = LocalDate.now(clock);
        if (checkIn.isBefore(today)) {
            throw new BusinessValidationException("Tanggal check-in tidak boleh di masa lalu (" + checkIn + ").");
        }
        try {
            return new DateRange(checkIn, checkOut);
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }
    }

    private BigDecimal validateDiscount(BigDecimal discountPercent) {
        BigDecimal discount = discountPercent == null ? BigDecimal.ZERO : discountPercent;
        if (discount.compareTo(BigDecimal.ZERO) < 0 || discount.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessValidationException("Diskon harus antara 0% sampai 100%.");
        }
        return discount;
    }
}
