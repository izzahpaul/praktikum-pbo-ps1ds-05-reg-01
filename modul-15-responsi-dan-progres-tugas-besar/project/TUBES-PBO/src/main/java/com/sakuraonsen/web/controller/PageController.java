package com.sakuraonsen.web.controller;

import com.sakuraonsen.model.Booking;
import com.sakuraonsen.model.BookingStatus;
import com.sakuraonsen.model.Customer;
import com.sakuraonsen.model.Invoice;
import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.service.BillingService;
import com.sakuraonsen.service.CustomerService;
import com.sakuraonsen.service.ReportService;
import com.sakuraonsen.service.PricingConfiguration;
import com.sakuraonsen.service.ReservationService;
import com.sakuraonsen.service.RoomService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller halaman Thymeleaf untuk seluruh antarmuka kerja resepsionis.
 */
@Controller
public class PageController {

    private final ReservationService reservationService;
    private final RoomService roomService;
    private final CustomerService customerService;
    private final BillingService billingService;
    private final ReportService reportService;
    private final PricingConfiguration pricingConfiguration;
    private final Clock clock;

    public PageController(ReservationService reservationService,
                          RoomService roomService,
                          CustomerService customerService,
                          BillingService billingService,
                          ReportService reportService,
                          PricingConfiguration pricingConfiguration,
                          Clock clock) {
        this.reservationService = reservationService;
        this.roomService = roomService;
        this.customerService = customerService;
        this.billingService = billingService;
        this.reportService = reportService;
        this.pricingConfiguration = pricingConfiguration;
        this.clock = clock;
    }

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("summary", reservationService.getDashboardToday());
        model.addAttribute("rooms", roomService.listRooms(null, null));
        return "dashboard";
    }

    @GetMapping("/rooms")
    public String rooms(@RequestParam(required = false) String type,
                        @RequestParam(required = false) RoomStatus status,
                        Model model) {
        LocalDate today = LocalDate.now(clock);
        List<Room> rooms = roomService.listRooms(type, status);
        List<LocalDate> timelineDays = java.util.stream.IntStream.range(0, 14)
                .mapToObj(today::plusDays)
                .toList();
        List<Booking> activeBookings = reservationService.searchBookings(null, today, today.plusDays(14), null)
                .stream()
                .filter(b -> b.getStatus().blocksRoom())
                .toList();

        model.addAttribute("rooms", rooms);
        model.addAttribute("roomTypes", roomService.getSupportedRoomTypes());
        model.addAttribute("statuses", RoomStatus.values());
        model.addAttribute("selectedType", type == null ? "" : type);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("timelineDays", timelineDays);
        model.addAttribute("activeBookings", activeBookings);
        model.addAttribute("pricingSettings", pricingConfiguration);
        model.addAttribute("today", today);
        return "rooms";
    }

    @GetMapping("/guests")
    public String guests(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("customers", customerService.searchCustomers(q));
        model.addAttribute("query", q == null ? "" : q);
        return "guests/list";
    }

    @GetMapping("/guests/{id}")
    public String guestDetail(@PathVariable Long id, Model model) {
        Customer customer = customerService.getCustomerById(id);
        model.addAttribute("customer", customer);
        return "guests/detail";
    }

    @GetMapping("/bookings")
    public String bookings(@RequestParam(required = false) BookingStatus status,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                           @RequestParam(required = false) String q,
                           Model model) {
        model.addAttribute("bookings", reservationService.searchBookings(status, from, to, q));
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("query", q == null ? "" : q);
        return "bookings/list";
    }

    @GetMapping("/bookings/new")
    public String newBookingWizard(@RequestParam(required = false) Long roomId,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
                                   Model model) {
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("defaultCheckIn", checkIn != null ? checkIn : today);
        model.addAttribute("defaultCheckOut", (checkIn != null ? checkIn : today).plusDays(1));
        model.addAttribute("preselectedRoomId", roomId);
        model.addAttribute("roomTypes", roomService.getSupportedRoomTypes());
        model.addAttribute("strategies", reservationService.getAvailableStrategies());
        return "bookings/new";
    }

    @GetMapping("/bookings/{code}")
    public String bookingDetail(@PathVariable String code, Model model) {
        Booking booking = reservationService.getBookingByCode(code);
        model.addAttribute("booking", booking);
        model.addAttribute("rooms", roomService.listRooms(null, null));
        model.addAttribute("strategies", reservationService.getAvailableStrategies());
        model.addAttribute("paymentMethods", billingService.getAvailablePaymentMethods());
        return "bookings/detail";
    }

    @GetMapping("/invoices/{code}")
    public String invoicePrint(@PathVariable String code, Model model) {
        Invoice invoice = billingService.getOrCreateInvoice(code);
        model.addAttribute("invoice", invoice);
        model.addAttribute("booking", invoice.getBooking());
        return "invoices/print";
    }

    @GetMapping("/reports")
    public String reports(@RequestParam(defaultValue = "MONTHLY") String period,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          Model model) {
        LocalDate refDate = (date != null) ? date : LocalDate.now(clock);
        model.addAttribute("summary", reportService.generateSummary(period, refDate));
        model.addAttribute("period", period.toUpperCase());
        model.addAttribute("refDate", refDate);
        return "reports";
    }
}
