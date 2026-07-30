package com.hotel_management.controller;

import com.hotel_management.model.Reservation;
import com.hotel_management.service.ReservationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/reservations")
/* Admins and managers can manage reservations */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class ReservationController {

    private final ReservationService reservationService;

    /* Constructor injection — replaces @Autowired field injection */
    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /* Standardized: was /create_reservation — now plain POST /api/reservations */
    @PostMapping
    public ResponseEntity<Reservation> createReservation(@Valid @RequestBody Reservation reservation) {
        return ResponseEntity.ok(reservationService.createReservation(reservation));
    }

    @GetMapping("/{reservationId}")
    public ResponseEntity<Reservation> getReservation(@PathVariable Long reservationId) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(reservationService.getReservationById(reservationId));
    }

    @PutMapping("/{reservationId}")
    public ResponseEntity<Reservation> updateReservation(@PathVariable Long reservationId, @Valid @RequestBody Reservation reservationDetails) {
        /* Service throws MyResourceNotFoundException if not found — null check removed */
        return ResponseEntity.ok(reservationService.updateReservation(reservationId, reservationDetails));
    }

    @DeleteMapping("/{reservationId}")
    public ResponseEntity<Void> deleteReservation(@PathVariable Long reservationId) {
        reservationService.deleteReservation(reservationId);
        return ResponseEntity.noContent().build();
    }

    /* Paginated list with optional status filter — e.g. GET /api/reservations?status=CONFIRMED&page=0 */
    @GetMapping
    public ResponseEntity<Page<Reservation>> listReservations(
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20) Pageable pageable) {
        if (status != null && !status.isBlank()) {
            return ResponseEntity.ok(reservationService.listReservationsByStatus(status, pageable));
        }
        return ResponseEntity.ok(reservationService.listReservations(pageable));
    }
}
