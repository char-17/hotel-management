package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.exceptions.ReservationConflictException;
import com.hotel_management.model.Guest;
import com.hotel_management.model.Reservation;
import com.hotel_management.model.ReservationStatus;
import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.repository.GuestRepository;
import com.hotel_management.repository.InvoiceRepository;
import com.hotel_management.repository.ReservationRepository;
import com.hotel_management.repository.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReservationService {

    /* Bookings with these statuses no longer hold their room's dates */
    private static final List<ReservationStatus> FREEING_STATUSES =
            List.of(ReservationStatus.CANCELLED, ReservationStatus.NO_SHOW);

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    /* The guest is loaded by id, like the room: a guest given only by id was answered with 500 */
    private final GuestRepository guestRepository;
    /* Read before a reservation is deleted: one with an invoice stays */
    private final InvoiceRepository invoiceRepository;
    /* Status changes are delegated to the desk rules instead of being repeated here */
    private final FrontDeskService frontDeskService;

    /* Booking entity removed — reservation is the single source of truth for room occupancy */
    public ReservationService(ReservationRepository reservationRepository,
                              RoomRepository roomRepository,
                              GuestRepository guestRepository,
                              InvoiceRepository invoiceRepository,
                              FrontDeskService frontDeskService) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.guestRepository = guestRepository;
        this.invoiceRepository = invoiceRepository;
        this.frontDeskService = frontDeskService;
    }

    @Transactional
    public Reservation createReservation(Reservation reservation) {
        /* Creating never overwrites: with an id and version in the request, save() would update that
           reservation and reset its status without the desk rules */
        reservation.setReservationId(null);
        reservation.setVersion(null);
        validateDates(reservation.getCheckInDate(), reservation.getCheckOutDate());
        /* A new booking cannot start as CHECKED_IN or later: the room would not follow */
        if (reservation.getStatus() == null) {
            reservation.setStatus(ReservationStatus.PENDING);
        }
        if (reservation.getStatus() != ReservationStatus.PENDING
                && reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new IllegalArgumentException("A new reservation must be PENDING or CONFIRMED");
        }
        /* Answer 400 instead of failing with 500 when the request has no room */
        if (reservation.getRoom() == null || reservation.getRoom().getId() == null) {
            throw new IllegalArgumentException("A room is required");
        }
        /* Take the room from the database, as updating does: a request that named the room only by
           its id was answered with 500 */
        reservation.setRoom(findRoom(reservation.getRoom().getId()));
        refusePastCheckIn(reservation.getCheckInDate());
        checkRoomFits(reservation.getRoom(), reservation.getNumberOfGuests(), true);
        reservation.setGuest(findGuest(reservation.getGuest()));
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
        VersionCheck.requireCurrent(reservationDetails.getVersion(), reservation.getVersion());

        validateDates(reservationDetails.getCheckInDate(), reservationDetails.getCheckOutDate());

        /* Take the room from the database: the one in the request is only a reference, and a status
           change below must see the room's real status */
        Room currentRoom = reservation.getRoom();
        Room room = reservationDetails.getRoom() == null ? currentRoom
                : findRoom(reservationDetails.getRoom().getId());
        if (room == null) {
            throw new IllegalArgumentException("A room is required");
        }
        /* Moving a guest who is in the room would leave the old room OCCUPIED and the new one free */
        if (reservation.getStatus() == ReservationStatus.CHECKED_IN
                && currentRoom != null && !currentRoom.getId().equals(room.getId())) {
            throw new IllegalArgumentException("Check the guest out before changing the room");
        }
        /* An arrival that already happened keeps its date; only a moved check-in must not be in the past */
        if (!reservationDetails.getCheckInDate().equals(reservation.getCheckInDate())) {
            refusePastCheckIn(reservationDetails.getCheckInDate());
        }
        boolean roomChanged = currentRoom == null || !currentRoom.getId().equals(room.getId());
        checkRoomFits(room, reservationDetails.getNumberOfGuests(), roomChanged);

        /* Check conflicts excluding the reservation being updated */
        checkForConflicts(room.getId(), reservationDetails.getCheckInDate(),
                reservationDetails.getCheckOutDate(), reservationId);

        reservation.setCheckInDate(reservationDetails.getCheckInDate());
        reservation.setCheckOutDate(reservationDetails.getCheckOutDate());
        reservation.setNumberOfGuests(reservationDetails.getNumberOfGuests());
        reservation.setGuest(findGuest(reservationDetails.getGuest()));
        reservation.setRoom(room);
        Reservation saved = reservationRepository.save(reservation);

        /* Status goes last, so the desk rules see the room and dates saved above; if they refuse,
           the whole edit is rolled back */
        ReservationStatus requested = reservationDetails.getStatus();
        if (requested == null || requested == saved.getStatus()) {
            return saved;
        }
        return frontDeskService.changeStatus(reservationId, requested);
    }

    private Room findRoom(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found with id: " + roomId));
    }

    /* The guest is optional; when given, the stored record is used, never the copy in the request */
    private Guest findGuest(Guest requested) {
        if (requested == null || requested.getGuestID() == null) {
            return null;
        }
        return guestRepository.findById(requested.getGuestID())
                .orElseThrow(() -> new MyResourceNotFoundException("Guest not found with id: " + requested.getGuestID()));
    }

    /* A reservation for 2001 was accepted; stays are booked from today on */
    private void refusePastCheckIn(LocalDate checkIn) {
        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Check-in date cannot be in the past");
        }
    }

    /* Fifty guests in a double room and bookings in a broken room were accepted. A booking made before
       the room went out of order can still be edited, so that rule applies only when the room is chosen */
    private void checkRoomFits(Room room, Integer numberOfGuests, boolean roomIsChosenNow) {
        if (roomIsChosenNow && room.getRoomStatus() == RoomStatus.OUT_OF_ORDER) {
            throw new IllegalArgumentException("Room " + room.getRoomNumber() + " is out of order");
        }
        if (numberOfGuests != null && numberOfGuests > room.getCapacity()) {
            throw new IllegalArgumentException("Room " + room.getRoomNumber() + " takes at most "
                    + room.getCapacity() + " guests");
        }
    }

    @Transactional
    public void deleteReservation(Long reservationId) {
        Reservation reservation = getReservationById(reservationId);
        /* Deleting the booking of a guest who is in the room would leave it stuck as OCCUPIED */
        if (reservation.getStatus() == ReservationStatus.CHECKED_IN) {
            throw new IllegalArgumentException("Check the guest out before deleting this reservation");
        }
        /* Invoices are never deleted, so their reservation stays too; the database refused it with a 500 */
        invoiceRepository.findByReservationReservationId(reservationId).ifPresent(invoice -> {
            throw new IllegalArgumentException("This reservation has invoice #" + invoice.getInvoiceId()
                    + ", so it is kept for the records");
        });
        reservationRepository.delete(reservation);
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

    /* Checks reservations only for date conflicts — Booking entity removed.
       excludeReservationId is null for create, or the current reservation's ID for update. */
    private void checkForConflicts(Long roomId, LocalDate checkIn, LocalDate checkOut,
                                   Long excludeReservationId) {
        /* Check against existing reservations (excluding cancelled and no-show ones, which free the room) */
        List<Reservation> conflictingReservations = excludeReservationId == null
                ? reservationRepository.findOverlapping(roomId, checkIn, checkOut, FREEING_STATUSES)
                : reservationRepository.findOverlappingExcluding(roomId, checkIn, checkOut, excludeReservationId, FREEING_STATUSES);

        if (!conflictingReservations.isEmpty()) {
            Reservation conflict = conflictingReservations.get(0);
            throw new ReservationConflictException(
                    "Room is already reserved from " + conflict.getCheckInDate()
                            + " to " + conflict.getCheckOutDate());
        }
    }
}
