package com.hotel_management.controller;


import com.hotel_management.model.Reservation;
import com.hotel_management.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
/* Admins and managers can manage reservations */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class ReservationController {
    @Autowired
    private ReservationService reservationService;

    /* Standardized: was /create_reservation — now plain POST /api/reservations */
    @PostMapping
    public ResponseEntity<Reservation> createReservation(@RequestBody Reservation reservation) {
        Reservation createdReservation = reservationService.createReservation(reservation);
        return ResponseEntity.ok(createdReservation);
    }

    @GetMapping("/{reservationId}")
    public ResponseEntity<Reservation> getReservation(@PathVariable Long reservationId) {
        Reservation reservation = reservationService.getReservationById(reservationId);
        return reservation != null ? ResponseEntity.ok(reservation) : ResponseEntity.notFound().build();
    }

    @PutMapping("/{reservationId}")
    public ResponseEntity<Reservation> updateReservation(@PathVariable Long reservationId, @RequestBody Reservation reservationDetails) {
        Reservation updatedReservation = reservationService.updateReservation(reservationId, reservationDetails);
        return updatedReservation != null ? ResponseEntity.ok(updatedReservation) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{reservationId}")
    public ResponseEntity<Void> deleteReservation(@PathVariable Long reservationId) {
        reservationService.deleteReservation(reservationId);
        return ResponseEntity.noContent().build();
    }

    /* Standardized: was /all_reservations — now plain GET /api/reservations */
    @GetMapping
    public ResponseEntity<List<Reservation>> listReservations() {
        List<Reservation> reservations = reservationService.listReservations();
        return ResponseEntity.ok(reservations);
    }
}
