package com.hotel_management.controller;

import com.hotel_management.model.Reservation;
import com.hotel_management.service.FrontDeskService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/* Front-desk operations: check-in, check-out, confirm, cancel.
   Manages the reservation lifecycle and triggers room status changes. */
@RestController
@RequestMapping("/api/front-desk")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'STAFF')")
public class FrontDeskController {

    private final FrontDeskService frontDeskService;

    public FrontDeskController(FrontDeskService frontDeskService) {
        this.frontDeskService = frontDeskService;
    }

    /* Check-in: reservation PENDING/CONFIRMED → CHECKED_IN, room → OCCUPIED */
    @PostMapping("/check-in/{reservationId}")
    public ResponseEntity<Reservation> checkIn(@PathVariable Long reservationId) {
        return ResponseEntity.ok(frontDeskService.checkIn(reservationId));
    }

    /* Check-out: reservation CHECKED_IN → CHECKED_OUT, room → DIRTY */
    @PostMapping("/check-out/{reservationId}")
    public ResponseEntity<Reservation> checkOut(@PathVariable Long reservationId) {
        return ResponseEntity.ok(frontDeskService.checkOut(reservationId));
    }

    /* Confirm: reservation PENDING → CONFIRMED */
    @PostMapping("/confirm/{reservationId}")
    public ResponseEntity<Reservation> confirm(@PathVariable Long reservationId) {
        return ResponseEntity.ok(frontDeskService.confirm(reservationId));
    }

    /* Cancel: reservation PENDING/CONFIRMED → CANCELLED */
    @PostMapping("/cancel/{reservationId}")
    public ResponseEntity<Reservation> cancel(@PathVariable Long reservationId) {
        return ResponseEntity.ok(frontDeskService.cancel(reservationId));
    }
}
