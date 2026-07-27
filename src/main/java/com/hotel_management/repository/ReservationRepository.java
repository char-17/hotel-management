package com.hotel_management.repository;

import com.hotel_management.model.Reservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /* Find reservations that overlap with the given date range for a specific room.
       Two ranges overlap when: existingCheckIn < newCheckOut AND newCheckIn < existingCheckOut.
       Excludes CANCELLED reservations since they no longer block the room. */
    @Query("SELECT r FROM Reservation r WHERE r.room.id = :roomId " +
            "AND r.checkInDate < :checkOut AND r.checkOutDate > :checkIn " +
            "AND (r.status IS NULL OR UPPER(r.status) <> 'CANCELLED')")
    List<Reservation> findOverlapping(@Param("roomId") Long roomId,
                                      @Param("checkIn") LocalDate checkIn,
                                      @Param("checkOut") LocalDate checkOut);

    /* Same query but excludes a specific reservation (used during updates) */
    @Query("SELECT r FROM Reservation r WHERE r.room.id = :roomId " +
            "AND r.reservationId <> :excludeId " +
            "AND r.checkInDate < :checkOut AND r.checkOutDate > :checkIn " +
            "AND (r.status IS NULL OR UPPER(r.status) <> 'CANCELLED')")
    List<Reservation> findOverlappingExcluding(@Param("roomId") Long roomId,
                                               @Param("checkIn") LocalDate checkIn,
                                               @Param("checkOut") LocalDate checkOut,
                                               @Param("excludeId") Long excludeId);

    /* Paginated filter by status (case-insensitive) */
    Page<Reservation> findByStatusIgnoreCase(String status, Pageable pageable);

    /* Count reservations by status (case-insensitive) — used for dashboard */
    long countByStatusIgnoreCase(String status);

    /* Count reservations with check-in date = today and specific status — today's expected arrivals */
    long countByCheckInDateAndStatusIgnoreCase(LocalDate checkInDate, String status);

    /* Count reservations with check-out date = today and status CHECKED_IN — today's expected departures */
    long countByCheckOutDateAndStatusIgnoreCase(LocalDate checkOutDate, String status);

    /* Find checked-in/checked-out reservations that overlap with a date range — for occupancy calculation */
    @Query("SELECT r FROM Reservation r WHERE " +
            "r.checkInDate < :to AND r.checkOutDate > :from " +
            "AND UPPER(r.status) IN ('CHECKED_IN', 'CHECKED_OUT')")
    List<Reservation> findStaysByDateRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    /* Find all reservations for a specific guest — guest history */
    List<Reservation> findByGuestGuestIDOrderByCheckInDateDesc(Long guestId);
}
