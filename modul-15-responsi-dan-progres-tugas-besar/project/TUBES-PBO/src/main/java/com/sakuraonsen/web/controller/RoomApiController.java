package com.sakuraonsen.web.controller;

import com.sakuraonsen.model.Room;
import com.sakuraonsen.model.RoomStatus;
import com.sakuraonsen.service.PricingConfiguration;
import com.sakuraonsen.service.ReservationService;
import com.sakuraonsen.service.RoomService;
import com.sakuraonsen.web.dto.PricingSettingsRequest;
import com.sakuraonsen.web.dto.RoomDto;
import com.sakuraonsen.web.dto.RoomRequest;
import com.sakuraonsen.web.dto.RoomStatusRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class RoomApiController {

    private final RoomService roomService;
    private final ReservationService reservationService;
    private final PricingConfiguration pricingConfiguration;

    public RoomApiController(RoomService roomService, ReservationService reservationService,
                             PricingConfiguration pricingConfiguration) {
        this.roomService = roomService;
        this.reservationService = reservationService;
        this.pricingConfiguration = pricingConfiguration;
    }

    @GetMapping("/pricing-settings")
    public PricingSettingsRequest getPricingSettings() {
        return currentPricingSettings();
    }

    @PutMapping("/pricing-settings")
    public PricingSettingsRequest updatePricingSettings(@Valid @RequestBody PricingSettingsRequest request) {
        pricingConfiguration.update(
                request.standardBasePrice(),
                request.deluxeBasePrice(),
                request.suiteBasePrice(),
                request.weekendIncreasePercent()
        );
        roomService.updateBasePrices(
                request.standardBasePrice(),
                request.deluxeBasePrice(),
                request.suiteBasePrice()
        );
        return currentPricingSettings();
    }

    @GetMapping("/rooms")
    public List<RoomDto> listRooms(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) RoomStatus status) {
        return roomService.listRooms(type, status).stream()
                .map(RoomDto::from)
                .toList();
    }

    @PostMapping("/rooms")
    public ResponseEntity<RoomDto> createRoom(@Valid @RequestBody RoomRequest request) {
        Room created = roomService.createRoom(
                request.roomType(),
                request.roomNumber(),
                request.basePrice(),
                request.capacity(),
                request.jumlahRuang(),
                request.aksesLounge()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(RoomDto.from(created));
    }

    @PutMapping("/rooms/{id}")
    public RoomDto updateRoom(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        Room updated = roomService.updateRoom(
                id,
                request.roomNumber(),
                request.basePrice(),
                request.capacity(),
                request.jumlahRuang(),
                request.aksesLounge()
        );
        return RoomDto.from(updated);
    }

    @PutMapping("/rooms/{id}/status")
    public RoomDto changeStatus(@PathVariable Long id, @Valid @RequestBody RoomStatusRequest request) {
        return RoomDto.from(roomService.changeStatus(id, request.status()));
    }

    @DeleteMapping("/rooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
    }

    private PricingSettingsRequest currentPricingSettings() {
        return new PricingSettingsRequest(
                pricingConfiguration.getStandardBasePrice(),
                pricingConfiguration.getDeluxeBasePrice(),
                pricingConfiguration.getSuiteBasePrice(),
                pricingConfiguration.getWeekendIncreasePercent()
        );
    }

    @GetMapping("/availability")
    public List<RoomDto> checkAvailability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "1") int guests,
            @RequestParam(required = false) String type) {
        return reservationService.findAvailableRooms(checkIn, checkOut, guests, type).stream()
                .map(RoomDto::from)
                .toList();
    }
}
