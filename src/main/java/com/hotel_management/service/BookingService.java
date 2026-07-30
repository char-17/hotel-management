package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.exceptions.ReservationConflictException;
import com.hotel_management.model.Booking;
import com.hotel_management.model.Reservation;
import com.hotel_management.model.ReservationStatus;
import com.hotel_management.model.Room;
import com.hotel_management.model.User;
import com.hotel_management.repository.BookingRepository;
import com.hotel_management.repository.ReservationRepository;
import com.hotel_management.repository.RoomRepository;
import com.hotel_management.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    /* Constructor injection — includes ReservationRepository for cross-table conflict checks */
    public BookingService(BookingRepository bookingRepository,
                          ReservationRepository reservationRepository,
                          RoomRepository roomRepository,
                          UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;
    }

    /* Paginated list of all bookings */
    @Transactional(readOnly = true)
    public Page<Booking> getAllBookings(Pageable pageable) {
        return bookingRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new MyResourceNotFoundException("Booking not found with id: " + id));
    }

    /* Validate room/user exist and check for date conflicts before persisting */
    @Transactional
    public Booking createBooking(Booking booking) {
        validateDates(booking.getCheckInDate(), booking.getCheckOutDate());

        Room room = roomRepository.findById(booking.getRoom().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found"));
        User user = userRepository.findById(booking.getUser().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("User not found"));

        checkForConflicts(room.getId(), booking.getCheckInDate(), booking.getCheckOutDate(), null);

        booking.setRoom(room);
        booking.setUser(user);
        return bookingRepository.save(booking);
    }

    /* Update booking — re-validates room/user and checks for date conflicts */
    @Transactional
    public Booking updateBooking(Long id, Booking bookingDetails) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new MyResourceNotFoundException("Booking not found with id: " + id));

        validateDates(bookingDetails.getCheckInDate(), bookingDetails.getCheckOutDate());

        Room room = roomRepository.findById(bookingDetails.getRoom().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found"));
        User user = userRepository.findById(bookingDetails.getUser().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("User not found"));

        /* Check conflicts excluding the booking being updated */
        checkForConflicts(room.getId(), bookingDetails.getCheckInDate(),
                bookingDetails.getCheckOutDate(), id);

        booking.setRoom(room);
        booking.setUser(user);
        booking.setCheckInDate(bookingDetails.getCheckInDate());
        booking.setCheckOutDate(bookingDetails.getCheckOutDate());
        return bookingRepository.save(booking);
    }

    @Transactional
    public void deleteBooking(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new MyResourceNotFoundException("Booking not found with id: " + id));
        bookingRepository.delete(booking);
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

    /* Cross-checks both bookings and reservations for date conflicts on the same room.
       excludeBookingId is null for create, or the current booking's ID for update. */
    private void checkForConflicts(Long roomId, LocalDate checkIn, LocalDate checkOut,
                                   Long excludeBookingId) {
        /* Check against existing bookings */
        List<Booking> conflictingBookings = excludeBookingId == null
                ? bookingRepository.findOverlapping(roomId, checkIn, checkOut)
                : bookingRepository.findOverlappingExcluding(roomId, checkIn, checkOut, excludeBookingId);

        if (!conflictingBookings.isEmpty()) {
            Booking conflict = conflictingBookings.get(0);
            throw new ReservationConflictException(
                    "Room is already booked from " + conflict.getCheckInDate()
                            + " to " + conflict.getCheckOutDate());
        }

        /* Check against existing reservations (excluding cancelled ones — pass cancelled status to filter) */
        List<Reservation> conflictingReservations =
                reservationRepository.findOverlapping(roomId, checkIn, checkOut, ReservationStatus.CANCELLED);
        if (!conflictingReservations.isEmpty()) {
            Reservation conflict = conflictingReservations.get(0);
            throw new ReservationConflictException(
                    "Room is already reserved from " + conflict.getCheckInDate()
                            + " to " + conflict.getCheckOutDate());
        }
    }
}
