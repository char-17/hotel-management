package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Booking;
import com.hotel_management.model.Room;
import com.hotel_management.model.User;
import com.hotel_management.repository.BookingRepository;
import com.hotel_management.repository.RoomRepository;
import com.hotel_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BookingService {

    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private UserRepository userRepository;

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    /* Fetch single booking by ID */
    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new MyResourceNotFoundException("Booking not found with id: " + id));
    }

    public Booking createBooking(Booking booking) {
        /* Validate that the referenced room and user exist */
        Room room = roomRepository.findById(booking.getRoom().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found"));
        User user = userRepository.findById(booking.getUser().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("User not found"));
        booking.setRoom(room);
        booking.setUser(user);
        return bookingRepository.save(booking);
    }

    /* Update booking — re-validates room and user references */
    public Booking updateBooking(Long id, Booking bookingDetails) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new MyResourceNotFoundException("Booking not found with id: " + id));

        Room room = roomRepository.findById(bookingDetails.getRoom().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found"));
        User user = userRepository.findById(bookingDetails.getUser().getId())
                .orElseThrow(() -> new MyResourceNotFoundException("User not found"));

        booking.setRoom(room);
        booking.setUser(user);
        booking.setCheckInDate(bookingDetails.getCheckInDate());
        booking.setCheckOutDate(bookingDetails.getCheckOutDate());
        return bookingRepository.save(booking);
    }

    /* Delete booking by ID */
    public void deleteBooking(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new MyResourceNotFoundException("Booking not found with id: " + id));
        bookingRepository.delete(booking);
    }
}
