package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.exceptions.ReservationConflictException;
import com.hotel_management.model.Booking;
import com.hotel_management.model.Reservation;
import com.hotel_management.model.ReservationStatus;
import com.hotel_management.repository.BookingRepository;
import com.hotel_management.repository.ReservationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final BookingRepository bookingRepository;

    public ReservationService(ReservationRepository reservationRepository,
                              BookingRepository bookingRepository) {
        this.reservationRepository = reservationRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional
    public Reservation createReservation(Reservation reservation) {
        validateDates(reservation.getCheckInDate(), reservation.getCheckOutDate());
        checkForConflicts(reservation.getRoom().getId(),
                reservation.getCheckInDate(), reservation.getCheckOutDate(), null);
        return reservationRepository.save(reservation);
    }

    @Transactional(readOnly = true)
    public Reservation getReservationById(Long reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new MyResourceNotFoundException("Reservation not found with id: " + reservationId));
    }

    @Transactional
    public Reservation updateReservation(Long reservationId, Reservation reservationDetails) {
        /* Fetch existing reservation or throw 404 */
        Reservation reservation = getReservationById(reservationId);

        validateDates(reservationDetails.getCheckInDate(), reservationDetails.getCheckOutDate());

        /* Check conflicts excluding the reservation being updated */
        Long roomId = reservationDetails.getRoom() != null
                ? reservationDetails.getRoom().getId()
                : reservation.getRoom().getId();
        checkForConflicts(roomId, reservationDetails.getCheckInDate(),
                reservationDetails.getCheckOutDate(), reservationId);

        reservation.setCheckInDate(reservationDetails.getCheckInDate());
        reservation.setCheckOutDate(reservationDetails.getCheckOutDate());
        reservation.setNumberOfGuests(reservationDetails.getNumberOfGuests());
        reservation.setStatus(reservationDetails.getStatus());
        reservation.setGuest(reservationDetails.getGuest());
        reservation.setRoom(reservationDetails.getRoom());
        return reservationRepository.save(reservation);
    }

    @Transactional
    public void deleteReservation(Long reservationId) {
        if (!reservationRepository.existsById(reservationId)) {
            throw new MyResourceNotFoundException("Reservation not found with id: " + reservationId);
        }
        reservationRepository.deleteById(reservationId);
    }

    /* Paginated list of all reservations */
    @Transactional(readOnly = true)
    public Page<Reservation> listReservations(Pageable pageable) {
        return reservationRepository.findAll(pageable);
    }

    /* Paginated filter by status — converts the String query param to enum */
    @Transactional(readOnly = true)
    public Page<Reservation> listReservationsByStatus(String status, Pageable pageable) {
        ReservationStatus enumStatus = ReservationStatus.valueOf(status.toUpperCase());
        return reservationRepository.findByStatus(enumStatus, pageable);
    }

    /* Validates that check-in is before check-out and both dates are present */
    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Check-in and check-out dates are required");
        }
        if (!checkIn.isBefore(checkOut)) {
            throw new IllegalArgumentException("Check-in date must be before check-out date");
        }
    }

    /* Cross-checks both reservations and bookings for date conflicts on the same room.
       excludeReservationId is null for create, or the current reservation's ID for update. */
    private void checkForConflicts(Long roomId, LocalDate checkIn, LocalDate checkOut,
                                   Long excludeReservationId) {
        /* Check against existing reservations (excluding cancelled ones) */
        List<Reservation> conflictingReservations = excludeReservationId == null
                ? reservationRepository.findOverlapping(roomId, checkIn, checkOut, ReservationStatus.CANCELLED)
                : reservationRepository.findOverlappingExcluding(roomId, checkIn, checkOut, excludeReservationId, ReservationStatus.CANCELLED);

        if (!conflictingReservations.isEmpty()) {
            Reservation conflict = conflictingReservations.get(0);
            throw new ReservationConflictException(
                    "Room is already reserved from " + conflict.getCheckInDate()
                            + " to " + conflict.getCheckOutDate());
        }

        /* Check against existing bookings — a booking means the room is occupied */
        List<Booking> conflictingBookings = bookingRepository.findOverlapping(roomId, checkIn, checkOut);
        if (!conflictingBookings.isEmpty()) {
            Booking conflict = conflictingBookings.get(0);
            throw new ReservationConflictException(
                    "Room is already booked from " + conflict.getCheckInDate()
                            + " to " + conflict.getCheckOutDate());
        }
    }
}
