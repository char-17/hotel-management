package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Invoice;
import com.hotel_management.model.PaymentStatus;
import com.hotel_management.model.Reservation;
import com.hotel_management.model.ReservationStatus;
import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.repository.InvoiceRepository;
import com.hotel_management.repository.ReservationRepository;
import com.hotel_management.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/* Handles front-desk operations: check-in and check-out.
   Coordinates reservation status and room status transitions. */
@Service
public class FrontDeskService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final InvoiceRepository invoiceRepository;

    public FrontDeskService(ReservationRepository reservationRepository,
                            RoomRepository roomRepository,
                            InvoiceRepository invoiceRepository) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.invoiceRepository = invoiceRepository;
    }

    /* Used when a reservation is edited: the new status goes through the same rules as the desk
       actions, so the room and the invoice follow. Setting the field directly skipped all of that */
    @Transactional
    public Reservation changeStatus(Long reservationId, ReservationStatus target) {
        return switch (target) {
            case CONFIRMED -> confirm(reservationId);
            case CHECKED_IN -> checkIn(reservationId);
            case CHECKED_OUT -> checkOut(reservationId);
            case CANCELLED -> cancel(reservationId);
            case NO_SHOW -> markNoShow(reservationId);
            case PENDING -> throw new IllegalArgumentException("A reservation cannot go back to PENDING");
        };
    }

    /* The guest never arrived — only possible before check-in */
    private Reservation markNoShow(Long reservationId) {
        Reservation reservation = findReservation(reservationId);
        if (reservation.getStatus() != ReservationStatus.PENDING
                && reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new IllegalArgumentException(
                    "Cannot mark as no-show — reservation status is '" + reservation.getStatus() + "'");
        }
        reservation.setStatus(ReservationStatus.NO_SHOW);
        return reservationRepository.save(reservation);
    }

    /* One lookup for every desk action instead of a copy in each */
    private Reservation findReservation(Long reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new MyResourceNotFoundException(
                        "Reservation not found with id: " + reservationId));
    }

    /* Check-in: validates reservation is PENDING or CONFIRMED, then sets
       reservation → CHECKED_IN and room → OCCUPIED */
    @Transactional
    public Reservation checkIn(Long reservationId) {
        Reservation reservation = findReservation(reservationId);

        /* Enum comparison replaces string equalsIgnoreCase */
        ReservationStatus currentStatus = reservation.getStatus();
        if (currentStatus != ReservationStatus.PENDING
                && currentStatus != ReservationStatus.CONFIRMED) {
            throw new IllegalArgumentException(
                    "Cannot check in — reservation status is '" + currentStatus
                            + "'. Expected PENDING or CONFIRMED.");
        }

        Room room = reservation.getRoom();
        if (room == null) {
            throw new IllegalArgumentException("Reservation has no room assigned");
        }

        /* Guests arrive during their stay: a booking for 2031 could be checked in today, which marked
           the room occupied for years */
        LocalDate today = LocalDate.now();
        if (today.isBefore(reservation.getCheckInDate())) {
            throw new IllegalArgumentException("This stay starts on " + reservation.getCheckInDate()
                    + "; check-in opens that day");
        }
        if (!today.isBefore(reservation.getCheckOutDate())) {
            throw new IllegalArgumentException("This stay ended on " + reservation.getCheckOutDate());
        }
        /* One guest party per room at a time, whatever the room's status says: an occupied room set to
           AVAILABLE by hand took a second guest */
        if (reservationRepository.existsByRoomIdAndStatus(room.getId(), ReservationStatus.CHECKED_IN)) {
            throw new IllegalArgumentException("Room " + room.getRoomNumber() + " already has a guest checked in");
        }

        /* Only AVAILABLE rooms can accept a check-in */
        if (room.getRoomStatus() != RoomStatus.AVAILABLE) {
            throw new IllegalArgumentException(
                    "Room " + room.getRoomNumber() + " is not available (current status: "
                            + room.getRoomStatus() + ")");
        }

        /* Transition: reservation → CHECKED_IN, room → OCCUPIED */
        reservation.setStatus(ReservationStatus.CHECKED_IN);
        room.setRoomStatus(RoomStatus.OCCUPIED);

        roomRepository.save(room);
        return reservationRepository.save(reservation);
    }

    /* Check-out: validates reservation is CHECKED_IN, then sets
       reservation → CHECKED_OUT, room → DIRTY, and creates an invoice
       (nights × room price per night). */
    @Transactional
    public Reservation checkOut(Long reservationId) {
        Reservation reservation = findReservation(reservationId);

        /* Enum comparison replaces string equalsIgnoreCase */
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new IllegalArgumentException(
                    "Cannot check out — reservation status is '" + reservation.getStatus()
                            + "'. Expected CHECKED_IN.");
        }

        Room room = reservation.getRoom();

        /* Transition: reservation → CHECKED_OUT, room → DIRTY */
        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        if (room != null) {
            room.setRoomStatus(RoomStatus.DIRTY);
            roomRepository.save(room);
        }

        Reservation saved = reservationRepository.save(reservation);

        /* Auto-generate invoice: nights × room price */
        generateInvoice(saved);

        return saved;
    }

    /* Calculates stay cost (nights × room price) and persists an invoice linked to the reservation */
    private void generateInvoice(Reservation reservation) {
        /* One invoice per reservation (unique in the database). One issued by hand before check-out is
           kept as it is: creating a second failed, and the guest could not be checked out */
        if (invoiceRepository.findByReservationReservationId(reservation.getReservationId()).isPresent()) {
            return;
        }
        Room room = reservation.getRoom();
        if (room == null || room.getRoomPrice() == null) {
            return;
        }

        long nights = ChronoUnit.DAYS.between(
                reservation.getCheckInDate(), reservation.getCheckOutDate());
        if (nights <= 0) {
            nights = 1;
        }

        BigDecimal totalAmount = room.getRoomPrice().multiply(BigDecimal.valueOf(nights));

        Invoice invoice = new Invoice();
        invoice.setReservation(reservation);
        invoice.setAmount(totalAmount);
        invoice.setDate(LocalDate.now());
        /* Enum-based payment status instead of magic string */
        invoice.setPaymentStatus(PaymentStatus.PENDING);
        invoiceRepository.save(invoice);
    }

    /* Cancel a PENDING or CONFIRMED reservation — frees the room slot */
    @Transactional
    public Reservation cancel(Long reservationId) {
        Reservation reservation = findReservation(reservationId);

        /* Enum comparison replaces string equalsIgnoreCase */
        ReservationStatus currentStatus = reservation.getStatus();
        if (currentStatus == ReservationStatus.CHECKED_IN) {
            throw new IllegalArgumentException(
                    "Cannot cancel — guest is already checked in. Use check-out instead.");
        }
        if (currentStatus == ReservationStatus.CHECKED_OUT
                || currentStatus == ReservationStatus.CANCELLED) {
            throw new IllegalArgumentException(
                    "Reservation is already " + currentStatus);
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        return reservationRepository.save(reservation);
    }

    /* Confirm a PENDING reservation */
    @Transactional
    public Reservation confirm(Long reservationId) {
        Reservation reservation = findReservation(reservationId);

        /* Enum comparison replaces string equalsIgnoreCase */
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Cannot confirm — reservation status is '" + reservation.getStatus()
                            + "'. Expected PENDING.");
        }

        reservation.setStatus(ReservationStatus.CONFIRMED);
        return reservationRepository.save(reservation);
    }
}
