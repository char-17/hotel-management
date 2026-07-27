package com.hotel_management.repository;

import com.hotel_management.model.Room;
import com.hotel_management.model.RoomStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    /* Find rooms by status — useful for availability checks and housekeeping queues */
    List<Room> findByRoomStatus(RoomStatus roomStatus);

    /* Count rooms by status — used for dashboard statistics */
    long countByRoomStatus(RoomStatus roomStatus);

    /* Paginated version for API list endpoints */
    Page<Room> findByRoomStatus(RoomStatus roomStatus, Pageable pageable);

    /* Find rooms that have NO overlapping reservations (excluding CANCELLED) and NO overlapping
       bookings for the given date range. These rooms are available for new reservations. */
    @Query("SELECT r FROM Room r WHERE r.roomStatus <> 'OUT_OF_ORDER' " +
            "AND r.id NOT IN (" +
            "  SELECT res.room.id FROM Reservation res " +
            "  WHERE res.checkInDate < :checkOut AND res.checkOutDate > :checkIn " +
            "  AND (res.status IS NULL OR UPPER(res.status) <> 'CANCELLED')" +
            ") " +
            "AND r.id NOT IN (" +
            "  SELECT b.room.id FROM Booking b " +
            "  WHERE b.checkInDate < :checkOut AND b.checkOutDate > :checkIn" +
            ")")
    List<Room> findAvailableRooms(@Param("checkIn") LocalDate checkIn,
                                  @Param("checkOut") LocalDate checkOut);

    /* Same availability query filtered by room type */
    @Query("SELECT r FROM Room r WHERE r.roomStatus <> 'OUT_OF_ORDER' " +
            "AND r.roomType = :roomType " +
            "AND r.id NOT IN (" +
            "  SELECT res.room.id FROM Reservation res " +
            "  WHERE res.checkInDate < :checkOut AND res.checkOutDate > :checkIn " +
            "  AND (res.status IS NULL OR UPPER(res.status) <> 'CANCELLED')" +
            ") " +
            "AND r.id NOT IN (" +
            "  SELECT b.room.id FROM Booking b " +
            "  WHERE b.checkInDate < :checkOut AND b.checkOutDate > :checkIn" +
            ")")
    List<Room> findAvailableRoomsByType(@Param("checkIn") LocalDate checkIn,
                                        @Param("checkOut") LocalDate checkOut,
                                        @Param("roomType") String roomType);
}
