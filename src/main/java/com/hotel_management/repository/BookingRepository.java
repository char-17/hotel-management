package com.hotel_management.repository;

import com.hotel_management.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /* Find bookings that overlap with the given date range for a specific room.
       Bookings have no status field — all active bookings are considered blocking. */
    @Query("SELECT b FROM Booking b WHERE b.room.id = :roomId " +
            "AND b.checkInDate < :checkOut AND b.checkOutDate > :checkIn")
    List<Booking> findOverlapping(@Param("roomId") Long roomId,
                                  @Param("checkIn") LocalDate checkIn,
                                  @Param("checkOut") LocalDate checkOut);

    /* Same query but excludes a specific booking (used during updates) */
    @Query("SELECT b FROM Booking b WHERE b.room.id = :roomId " +
            "AND b.id <> :excludeId " +
            "AND b.checkInDate < :checkOut AND b.checkOutDate > :checkIn")
    List<Booking> findOverlappingExcluding(@Param("roomId") Long roomId,
                                           @Param("checkIn") LocalDate checkIn,
                                           @Param("checkOut") LocalDate checkOut,
                                           @Param("excludeId") Long excludeId);
}
