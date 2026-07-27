package com.hotel_management.controller;

import com.hotel_management.model.Booking;
import com.hotel_management.service.BookingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.access.prepost.PreAuthorize;

@RestController
/* Standardized: /api/bookings — was /api/auth with /bookings subpath */
@RequestMapping("/api/bookings")
/* Admins, managers, and staff can handle bookings */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'STAFF')")
public class BookingController {

    private final BookingService bookingService;

    /* Constructor injection — replaces @Autowired field injection */
    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /* Paginated bookings list — e.g. GET /api/bookings?page=0&size=20&sort=checkInDate,desc */
    @GetMapping
    public ResponseEntity<Page<Booking>> getAllBookings(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(bookingService.getAllBookings(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Booking> getBookingById(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBookingById(id));
    }

    @PostMapping
    public ResponseEntity<Booking> createBooking(@RequestBody Booking booking) {
        return ResponseEntity.ok(bookingService.createBooking(booking));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Booking> updateBooking(@PathVariable Long id, @RequestBody Booking booking) {
        return ResponseEntity.ok(bookingService.updateBooking(id, booking));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBooking(@PathVariable Long id) {
        bookingService.deleteBooking(id);
        return ResponseEntity.noContent().build();
    }
}
