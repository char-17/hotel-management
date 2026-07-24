package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Reservation;
import com.hotel_management.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;

    public ReservationService(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Reservation createReservation(Reservation reservation) {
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

    @Transactional(readOnly = true)
    public List<Reservation> listReservations() {
        return reservationRepository.findAll();
    }
}
