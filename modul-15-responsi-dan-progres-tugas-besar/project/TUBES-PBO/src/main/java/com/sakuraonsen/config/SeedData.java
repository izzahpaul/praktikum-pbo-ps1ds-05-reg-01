package com.sakuraonsen.config;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.CodeGenerator;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.DateRange;
import com.sakuraonsen.model.DeluxeRoom;
import com.sakuraonsen.model.Invoice;
import com.sakuraonsen.model.Payment;
import com.sakuraonsen.model.Receptionist;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.model.StandardRoom;
import com.sakuraonsen.model.Suite;
import com.sakuraonsen.payment.CashPayment;
import com.sakuraonsen.payment.PaymentMethod;
import com.sakuraonsen.payment.PaymentReceipt;
import com.sakuraonsen.payment.QrisPayment;
import com.sakuraonsen.pricing.DiscountPricing;
import com.sakuraonsen.pricing.PricingStrategy;
import com.sakuraonsen.pricing.RegularPricing;
import com.sakuraonsen.pricing.WeekendPricing;
import com.sakuraonsen.repository.BookingRepository;
import com.sakuraonsen.repository.CustomerRepository;
import com.sakuraonsen.repository.InvoiceRepository;
import com.sakuraonsen.repository.PaymentRepository;
import com.sakuraonsen.repository.RoomRepository;
import com.sakuraonsen.repository.UserRepository;
import com.sakuraonsen.service.PricingConfiguration;
import com.sakuraonsen.service.RoomPricingCalculator;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Pengisi data awal demo (in-memory) saat aplikasi dijalankan.
 */
@Component
public class SeedData implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegularPricing regularPricing;
    private final WeekendPricing weekendPricing;
    private final DiscountPricing discountPricing;
    private final CashPayment cashPayment;
    private final QrisPayment qrisPayment;
    private final PricingConfiguration pricingConfiguration;
    private final RoomPricingCalculator pricingCalculator;
    private final Clock clock;

    public SeedData(UserRepository userRepository,
                    RoomRepository roomRepository,
                    CustomerRepository customerRepository,
                    BookingRepository bookingRepository,
                    PaymentRepository paymentRepository,
                    InvoiceRepository invoiceRepository,
                    PasswordEncoder passwordEncoder,
                    RegularPricing regularPricing,
                    WeekendPricing weekendPricing,
                    DiscountPricing discountPricing,
                    CashPayment cashPayment,
                    QrisPayment qrisPayment,
                    PricingConfiguration pricingConfiguration,
                    RoomPricingCalculator pricingCalculator,
                    Clock clock) {
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.passwordEncoder = passwordEncoder;
        this.regularPricing = regularPricing;
        this.weekendPricing = weekendPricing;
        this.discountPricing = discountPricing;
        this.cashPayment = cashPayment;
        this.qrisPayment = qrisPayment;
        this.pricingConfiguration = pricingConfiguration;
        this.pricingCalculator = pricingCalculator;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (roomRepository.count() > 0) {
            return;
        }
        seedAll();
    }

    public void seedAll() {
        LocalDate today = LocalDate.now(clock);

        // 1. Akun resepsionis (2 akun)
        Receptionist rina = (Receptionist) userRepository.save(new Receptionist(
                null, "rina", passwordEncoder.encode("sakura123"), "Rina Takahashi", "Pagi (07:00-15:00)"));
        Receptionist kenji = (Receptionist) userRepository.save(new Receptionist(
                null, "kenji", passwordEncoder.encode("onsen123"), "Kenji Sato", "Malam (15:00-23:00)"));

        // 2. Kamar (10 kamar: 4 Standard, 4 Deluxe, 2 Suite; 1 kamar MAINTENANCE)
        Room r101 = roomRepository.save(new StandardRoom(null, "101", pricingConfiguration.getStandardBasePrice(), 2, RoomStatus.OCCUPIED));
        Room r102 = roomRepository.save(new StandardRoom(null, "102", pricingConfiguration.getStandardBasePrice(), 2, RoomStatus.AVAILABLE));
        Room r103 = roomRepository.save(new StandardRoom(null, "103", pricingConfiguration.getStandardBasePrice(), 2, RoomStatus.CLEANING));
        Room r104 = roomRepository.save(new StandardRoom(null, "104", pricingConfiguration.getStandardBasePrice(), 2, RoomStatus.MAINTENANCE));

        Room r201 = roomRepository.save(new DeluxeRoom(null, "201", pricingConfiguration.getDeluxeBasePrice(), 3, RoomStatus.OCCUPIED));
        Room r202 = roomRepository.save(new DeluxeRoom(null, "202", pricingConfiguration.getDeluxeBasePrice(), 3, RoomStatus.AVAILABLE));
        Room r203 = roomRepository.save(new DeluxeRoom(null, "203", pricingConfiguration.getDeluxeBasePrice(), 3, RoomStatus.AVAILABLE));
        Room r204 = roomRepository.save(new DeluxeRoom(null, "204", pricingConfiguration.getDeluxeBasePrice(), 3, RoomStatus.OCCUPIED));

        Room r301 = roomRepository.save(new Suite(null, "301", pricingConfiguration.getSuiteBasePrice(), 4, RoomStatus.OCCUPIED, 2, true));
        Room r302 = roomRepository.save(new Suite(null, "302", pricingConfiguration.getSuiteBasePrice(), 4, RoomStatus.AVAILABLE, 3, true));

        // 3. Tamu (10 tamu)
        List<Customer> customers = List.of(
                customerRepository.save(new Customer(null, "Ananda Pratama", "3302110405950001", "081234567801", "ananda.p@mail.id", "Preferensi bantal keras")),
                customerRepository.save(new Customer(null, "Siti Nurhaliza", "3302121808920002", "081234567802", "siti.nur@mail.id", "Alergi makanan laut")),
                customerRepository.save(new Customer(null, "Haruto Watanabe", "JP-88412093", "081345678903", "haruto.w@jp-mail.com", "Butuh yukata ukuran L")),
                customerRepository.save(new Customer(null, "Budi Santoso", "3174051102880004", "081298765404", "budi.s@mail.id", "Tamu perusahaan rutin")),
                customerRepository.save(new Customer(null, "Mei Lin Tan", "SG-55019283", "081567890105", "meilin@sg-post.com", "Check-in sore hari")),
                customerRepository.save(new Customer(null, "Dimas Wijaya", "3273012203900006", "081778899006", "dimas.w@mail.id", "")),
                customerRepository.save(new Customer(null, "Nadia Kusuma", "3302041509960007", "081889900107", "nadia.k@mail.id", "Kamar tenang jauh dari lift")),
                customerRepository.save(new Customer(null, "Rizky Ramadhan", "3578021901940008", "081990011208", "rizky.r@mail.id", "")),
                customerRepository.save(new Customer(null, "Yuki Nakamura", "JP-44910284", "081223344509", "yuki.n@jp-mail.com", "Pesan layanan teh sore")),
                customerRepository.save(new Customer(null, "Dewi Lestari", "3302152706910010", "081334455610", "dewi.l@mail.id", "Honeymoon anniversary"))
        );

        // 4. 15 Booking campuran status (tanpa overlap antar CONFIRMED/CHECKED_IN)
        // --- CHECKED_IN (menginap saat ini; 2 di antaranya berangkat hari ini) ---
        Booking b1 = seedBooking("SO-SEED-1001", customers.get(0), r101, today.minusDays(2), today, 2,
                BookingStatus.CHECKED_IN, regularPricing, rina, today.minusDays(2).atTime(14, 15), null);
        seedPayment(b1, b1.calculateTotal(), cashPayment, rina, today.minusDays(2).atTime(14, 20));

        Booking b2 = seedBooking("SO-SEED-1002", customers.get(1), r204, today.minusDays(1), today, 2,
                BookingStatus.CHECKED_IN, regularPricing, kenji, today.minusDays(1).atTime(15, 10), null);
        seedPayment(b2, new BigDecimal("500000"), qrisPayment, kenji, today.minusDays(1).atTime(15, 15)); // Sisa tagihan

        Booking b3 = seedBooking("SO-SEED-1003", customers.get(2), r201, today.minusDays(1), today.plusDays(2), 2,
                BookingStatus.CHECKED_IN, discountPricing, rina, today.minusDays(1).atTime(14, 30), null);
        seedPayment(b3, new BigDecimal("1000000"), cashPayment, rina, today.minusDays(1).atTime(14, 35)); // DP

        Booking b4 = seedBooking("SO-SEED-1004", customers.get(3), r301, today.minusDays(2), today.plusDays(1), 3,
                BookingStatus.CHECKED_IN, discountPricing, kenji, today.minusDays(2).atTime(16, 0), null);
        seedPayment(b4, b4.calculateTotal(), qrisPayment, kenji, today.minusDays(2).atTime(16, 5));

        // --- CONFIRMED: Kedatangan hari ini (termasuk back-to-back di kamar 101!) ---
        Booking b5 = seedBooking("SO-SEED-1005", customers.get(4), r101, today, today.plusDays(2), 2,
                BookingStatus.CONFIRMED, weekendPricing, rina, today.minusDays(3).atTime(10, 0), null);
        seedPayment(b5, new BigDecimal("400000"), qrisPayment, rina, today.minusDays(3).atTime(10, 10));

        Booking b6 = seedBooking("SO-SEED-1006", customers.get(5), r102, today, today.plusDays(3), 1,
                BookingStatus.CONFIRMED, discountPricing, kenji, today.minusDays(1).atTime(19, 20), null);

        Booking b7 = seedBooking("SO-SEED-1007", customers.get(6), r202, today, today.plusDays(1), 2,
                BookingStatus.CONFIRMED, regularPricing, rina, today.minusDays(2).atTime(11, 45), null);
        seedPayment(b7, b7.calculateTotal(), qrisPayment, rina, today.minusDays(2).atTime(11, 50));

        Booking b8 = seedBooking("SO-SEED-1008", customers.get(9), r302, today, today.plusDays(2), 2,
                BookingStatus.CONFIRMED, weekendPricing, rina, today.minusDays(4).atTime(13, 0), null);
        seedPayment(b8, new BigDecimal("1500000"), cashPayment, rina, today.minusDays(4).atTime(13, 5));

        // --- CONFIRMED: Kedatangan mendatang ---
        Booking b9 = seedBooking("SO-SEED-1009", customers.get(7), r203, today.plusDays(1), today.plusDays(4), 3,
                BookingStatus.CONFIRMED, discountPricing, kenji, today.minusDays(1).atTime(20, 0), null);

        Booking b10 = seedBooking("SO-SEED-1010", customers.get(8), r103, today.plusDays(2), today.plusDays(5), 2,
                BookingStatus.CONFIRMED, discountPricing, rina, today.atTime(9, 15), null);

        Booking b11 = seedBooking("SO-SEED-1011", customers.get(0), r301, today.plusDays(4), today.plusDays(6), 4,
                BookingStatus.CONFIRMED, weekendPricing, kenji, today.atTime(11, 0), null);

        // --- CHECKED_OUT: Historis (termasuk kamar 103 yang sedang CLEANING hari ini) ---
        Booking b12 = seedBooking("SO-SEED-1012", customers.get(4), r103, today.minusDays(2), today, 2,
                BookingStatus.CHECKED_OUT, regularPricing, rina, today.minusDays(2).atTime(14, 0), null);
        seedPayment(b12, b12.calculateTotal(), cashPayment, rina, today.atTime(10, 30));

        Booking b13 = seedBooking("SO-SEED-1013", customers.get(7), r202, today.minusDays(5), today.minusDays(2), 2,
                BookingStatus.CHECKED_OUT, discountPricing, kenji, today.minusDays(5).atTime(15, 0), null);
        seedPayment(b13, b13.calculateTotal(), qrisPayment, kenji, today.minusDays(2).atTime(11, 15));

        Booking b14 = seedBooking("SO-SEED-1014", customers.get(8), r302, today.minusDays(4), today.minusDays(2), 2,
                BookingStatus.CHECKED_OUT, weekendPricing, rina, today.minusDays(4).atTime(14, 10), null);
        seedPayment(b14, b14.calculateTotal(), cashPayment, rina, today.minusDays(2).atTime(11, 45));

        // --- CANCELLED ---
        seedBooking("SO-SEED-1015", customers.get(5), r203, today.plusDays(5), today.plusDays(7), 2,
                BookingStatus.CANCELLED, regularPricing, kenji, today.minusDays(3).atTime(17, 0),
                "Tamu menunda jadwal perjalanan dinas");
    }

    private Booking seedBooking(String code, Customer customer, Room room, LocalDate checkIn, LocalDate checkOut,
                                int guests, BookingStatus status, PricingStrategy strategy,
                                Receptionist receptionist, LocalDateTime createdAt, String cancelReason) {
        DateRange dateRange = new DateRange(checkIn, checkOut);
        BigDecimal discount = strategy.getCode().equals("DISCOUNT") && dateRange.nights() >= 3
                ? new BigDecimal("10")
                : BigDecimal.ZERO;
        Booking booking = Booking.restore(
                code, customer, room, dateRange,
                guests, status, strategy, receptionist, createdAt, cancelReason, discount,
                pricingCalculator.calculateBreakdown(room, dateRange, discount));
        customer.addBooking(booking);
        return bookingRepository.save(booking);
    }

    private void seedPayment(Booking booking, BigDecimal amount, PaymentMethod method,
                             Receptionist receptionist, LocalDateTime paidAt) {
        PaymentReceipt receipt = method.processPayment(amount, amount);
        Payment payment = new Payment(
                null, booking, receipt.appliedAmount(), receipt.tenderedAmount(),
                receipt.changeAmount(), method, receipt.referenceCode(), paidAt, receptionist);
        booking.addPayment(payment);
        paymentRepository.save(payment);
        bookingRepository.save(booking);

        if (booking.getInvoice() == null) {
            Invoice invoice = new Invoice(CodeGenerator.nextInvoiceNumber(paidAt.toLocalDate()), booking, paidAt);
            booking.attachInvoice(invoice);
            invoiceRepository.save(invoice);
        }
    }
}
