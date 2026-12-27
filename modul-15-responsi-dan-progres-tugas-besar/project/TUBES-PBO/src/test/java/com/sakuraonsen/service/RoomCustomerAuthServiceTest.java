package com.sakuraonsen.service;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.pricing.RegularPricing;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.CustomerRepository;
import com.sakuraonsen.repository.RoomRepository;
import com.sakuraonsen.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomCustomerAuthServiceTest {

    private RoomRepository roomRepository;
    private CustomerRepository customerRepository;
    private BookingRepository bookingRepository;
    private UserRepository userRepository;
    private RoomService roomService;
    private CustomerService customerService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        roomRepository = new RoomRepository();
        customerRepository = new CustomerRepository();
        bookingRepository = new BookingRepository();
        userRepository = new UserRepository();

        roomService = new RoomService(
                roomRepository,
                bookingRepository,
                List.of(new StandardRoomFactory(), new DeluxeRoomFactory(), new SuiteRoomFactory())
        );
        customerService = new CustomerService(customerRepository, bookingRepository);
        authService = new AuthService(userRepository, new BCryptPasswordEncoder());
    }

    @Test
    void roomCrudEnforcesUniqueNumberAndDeletionRules() {
        Room std = roomService.createRoom("Standard", "101", new BigDecimal("650000"), 2, null, null);
        Room suite = roomService.createRoom("Suite", "301", new BigDecimal("1850000"), 4, 3, true);

        assertEquals("Standard", std.getRoomType());
        assertEquals("Suite", suite.getRoomType());

        // Nomor kamar duplikat ditolak
        assertThrows(ConflictException.class,
                () -> roomService.createRoom("Deluxe", "101", new BigDecimal("1050000"), 3, null, null));

        // Update kamar
        roomService.updateRoom(suite.getRoomId(), "301A", new BigDecimal("1950000"), 4, 4, false);
        assertEquals("301A", roomService.getRoomById(suite.getRoomId()).getRoomNumber());

        // Hapus gagal jika ada booking CONFIRMED
        Customer customer = customerService.createCustomer("Ananda", "3302110405950001", "081234567801", "", "");
        Receptionist rina = new Receptionist(1L, "rina", "hash", "Rina Takahashi");
        Booking activeBooking = new Booking("SO-DEL-1", customer, std,
                new DateRange(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 17)),
                2, new RegularPricing(), rina, LocalDateTime.now());
        bookingRepository.save(activeBooking);

        assertThrows(ConflictException.class, () -> roomService.deleteRoom(std.getRoomId()));
        assertThrows(ConflictException.class, () -> customerService.deleteCustomer(customer.getCustomerId()));

        // Setelah dibatalkan, kamar dan tamu dapat dihapus
        activeBooking.cancel("Tidak jadi");
        bookingRepository.save(activeBooking);
        roomService.deleteRoom(std.getRoomId());
        customerService.deleteCustomer(customer.getCustomerId());
        assertEquals(1, roomRepository.count());
        assertEquals(0, customerRepository.count());
    }

    @Test
    void customerSearchAndUniqueIdentityWorkProperly() {
        Customer c = customerService.createCustomer("Mei Lin", "SG-55019283", "081567890105", "mei@sg.com", "VIP");
        assertThrows(ConflictException.class,
                () -> customerService.createCustomer("Duplikat", "SG-55019283", "081999999999", "", ""));

        assertEquals(1, customerService.searchCustomers("55019283").size());
        assertEquals(1, customerService.searchCustomers("Mei").size());
        customerService.updateCustomer(c.getCustomerId(), "Mei Lin Tan", "SG-55019283", "081567890105", "mei@sg.com", "");
        assertEquals("Mei Lin Tan", customerService.getCustomerById(c.getCustomerId()).getName());
    }

    @Test
    void authServiceAuthenticatesWithBcrypt() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        userRepository.save(new Receptionist(null, "rina", encoder.encode("sakura123"), "Rina Takahashi"));

        assertTrue(authService.authenticate("rina", "sakura123").isPresent());
        assertTrue(authService.authenticate("rina", "salah").isEmpty());
        assertEquals("Rina Takahashi", authService.getReceptionistByUsername("rina").getFullName());
    }
}
