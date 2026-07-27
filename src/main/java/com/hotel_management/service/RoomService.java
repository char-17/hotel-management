package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.repository.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    /* New rooms default to AVAILABLE if no status provided */
    @Transactional
    public Room createRoom(Room room) {
        if (room.getRoomStatus() == null) {
            room.setRoomStatus(RoomStatus.AVAILABLE);
        }
        return roomRepository.save(room);
    }

    @Transactional(readOnly = true)
    public Room getRoomById(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new MyResourceNotFoundException("Room not found with id: " + roomId));
    }

    @Transactional
    public Room updateRoom(Long roomId, Room roomDetails) {
        /* Fetch existing room or throw 404 */
        Room room = getRoomById(roomId);
        room.setRoomNumber(roomDetails.getRoomNumber());
        room.setRoomType(roomDetails.getRoomType());
        room.setCapacity(roomDetails.getCapacity());
        room.setRoomPrice(roomDetails.getRoomPrice());
        room.setRoomStatus(roomDetails.getRoomStatus());
        return roomRepository.save(room);
    }

    @Transactional
    public void deleteRoom(Long roomId) {
        /* Verify the room exists before deleting */
        if (!roomRepository.existsById(roomId)) {
            throw new MyResourceNotFoundException("Room not found with id: " + roomId);
        }
        roomRepository.deleteById(roomId);
    }

    /* Paginated list of all rooms */
    @Transactional(readOnly = true)
    public Page<Room> listRooms(Pageable pageable) {
        return roomRepository.findAll(pageable);
    }

    /* Paginated filter by status — e.g. all AVAILABLE or all DIRTY rooms */
    @Transactional(readOnly = true)
    public Page<Room> listRoomsByStatus(RoomStatus status, Pageable pageable) {
        return roomRepository.findByRoomStatus(status, pageable);
    }

    /* Find rooms available for a date range — checks both reservations and bookings.
       Optionally filters by room type. Validates date range before querying. */
    @Transactional(readOnly = true)
    public List<Room> findAvailableRooms(LocalDate checkIn, LocalDate checkOut, String roomType) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Check-in and check-out dates are required");
        }
        if (!checkIn.isBefore(checkOut)) {
            throw new IllegalArgumentException("Check-in date must be before check-out date");
        }
        if (roomType != null && !roomType.isBlank()) {
            return roomRepository.findAvailableRoomsByType(checkIn, checkOut, roomType);
        }
        return roomRepository.findAvailableRooms(checkIn, checkOut);
    }
}
