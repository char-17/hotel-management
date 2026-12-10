package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.ReservationStatus;
import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.repository.HousekeepingRepository;
import com.hotel_management.repository.ReservationRepository;
import com.hotel_management.repository.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class RoomService {

    private static final String OCCUPIED_BY_CHECK_IN_ONLY = "A room becomes OCCUPIED by checking a guest in";

    private final RoomRepository roomRepository;
    /* Read before a room is deleted, so the refusal can say what still uses it */
    private final ReservationRepository reservationRepository;
    private final HousekeepingRepository housekeepingRepository;

    public RoomService(RoomRepository roomRepository, ReservationRepository reservationRepository,
                       HousekeepingRepository housekeepingRepository) {
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
        this.housekeepingRepository = housekeepingRepository;
    }

    /* New rooms default to AVAILABLE if no status provided */
    @Transactional
    public Room createRoom(Room room) {
        /* Creating never overwrites: with the id and version of an existing room, save() updated it */
        room.setId(null);
        room.setVersion(null);
        requireFreeNumber(room.getRoomNumber(), null);
        if (room.getRoomStatus() == null) {
            room.setRoomStatus(RoomStatus.AVAILABLE);
        }
        if (room.getRoomStatus() == RoomStatus.OCCUPIED) {
            throw new IllegalArgumentException(OCCUPIED_BY_CHECK_IN_ONLY);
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
        VersionCheck.requireCurrent(roomDetails.getVersion(), room.getVersion());
        requireFreeNumber(roomDetails.getRoomNumber(), roomId);
        requireStatusFollowsGuests(room, roomDetails.getRoomStatus());
        room.setRoomNumber(roomDetails.getRoomNumber());
        room.setRoomType(roomDetails.getRoomType());
        room.setCapacity(roomDetails.getCapacity());
        room.setRoomPrice(roomDetails.getRoomPrice());
        room.setRoomStatus(roomDetails.getRoomStatus());
        return roomRepository.save(room);
    }

    @Transactional
    public void deleteRoom(Long roomId) {
        /* Fetch existing room or throw 404 */
        Room room = getRoomById(roomId);
        /* A room with history stays for the records; the database refused the delete with a 500 */
        if (reservationRepository.existsByRoomId(roomId)) {
            throw new IllegalArgumentException("Room " + room.getRoomNumber()
                    + " has reservations, so it cannot be deleted; mark it OUT_OF_ORDER instead");
        }
        if (housekeepingRepository.existsByRoomId(roomId)) {
            throw new IllegalArgumentException("Room " + room.getRoomNumber()
                    + " has housekeeping tasks; delete them first");
        }
        roomRepository.delete(room);
    }

    /* "Occupied" follows the guests: only a check-in sets it and only a check-out ends it. Set by hand,
       an occupied room with a guest in it became AVAILABLE and took a second check-in. A room stuck as
       occupied with nobody checked in can still be corrected */
    private void requireStatusFollowsGuests(Room room, RoomStatus newStatus) {
        boolean guestInRoom = reservationRepository.existsByRoomIdAndStatus(room.getId(), ReservationStatus.CHECKED_IN);
        if (guestInRoom && newStatus != RoomStatus.OCCUPIED) {
            throw new IllegalArgumentException("Room " + room.getRoomNumber()
                    + " has a guest checked in; check them out to free it");
        }
        if (!guestInRoom && newStatus == RoomStatus.OCCUPIED && room.getRoomStatus() != RoomStatus.OCCUPIED) {
            throw new IllegalArgumentException(OCCUPIED_BY_CHECK_IN_ONLY);
        }
    }

    /* Two rooms with one number cannot be told apart at the desk. ownId skips the room being edited */
    private void requireFreeNumber(String roomNumber, Long ownId) {
        boolean taken = ownId == null
                ? roomRepository.existsByRoomNumber(roomNumber)
                : roomRepository.existsByRoomNumberAndIdNot(roomNumber, ownId);
        if (taken) {
            throw new IllegalArgumentException("Room number " + roomNumber + " is already taken");
        }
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
