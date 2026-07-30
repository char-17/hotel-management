package com.hotel_management.repository;

import com.hotel_management.model.Reservation;
import com.hotel_management.model.ReservationStatus;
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
       Excludes reservations with the given cancelled status since they no longer block the room. */
    @Query("SELECT r FROM Reservation r WHERE r.room.id = :roomId " +
            "AND r.checkInDate < :checkOut AND r.checkOutDate > :checkIn " +
            "AND (r.status IS NULL OR r.status <> :cancelledStatus)")
    List<Reservation> findOverlapping(@Param("roomId") Long roomId,
                                      @Param("checkIn") LocalDate checkIn,
                                      @Param("checkOut") LocalDate checkOut,
                                      @Param("cancelledStatus") ReservationStatus cancelledStatus);

    /* Same query but excludes a specific reservation (used during updates) */
    @Query("SELECT r FROM Reservation r WHERE r.room.id = :roomId " +
            "AND r.reservationId <> :excludeId " +
            "AND r.checkInDate < :checkOut AND r.checkOutDate > :checkIn " +
            "AND (r.status IS NULL OR r.status <> :cancelledStatus)")
    List<Reservation> findOverlappingExcluding(@Param("roomId") Long roomId,
                                               @Param("checkIn") LocalDate checkIn,
                                               @Param("checkOut") LocalDate checkOut,
                                               @Param("excludeId") Long excludeId,
                                               @Param("cancelledStatus") ReservationStatus cancelledStatus);

    /* Paginated filter by status — enum-based, no case sensitivity needed */
    Page<Reservation> findByStatus(ReservationStatus status, Pageable pageable);

    /* Count reservations by status — used for dashboard */
    long countByStatus(ReservationStatus status);

    /* Count reservations with check-in date = today and specific status — today's expected arrivals */
    long countByCheckInDateAndStatus(LocalDate checkInDate, ReservationStatus status);

    /* Count reservations with check-out date = today and status — today's expected departures */
    long countByCheckOutDateAndStatus(LocalDate checkOutDate, ReservationStatus status);

    /* Find reservations that overlap with a date range and have one of the given statuses — for occupancy */
    @Query("SELECT r FROM Reservation r WHERE " +
            "r.checkInDate < :to AND r.checkOutDate > :from " +
            "AND r.status IN :statuses")
    List<Reservation> findStaysByDateRange(@Param("from") LocalDate from,
                                           @Param("to") LocalDate to,
                                           @Param("statuses") List<ReservationStatus> statuses);

    /* Find all reservations for a specific guest — guest history */
    List<Reservation> findByGuestGuestIDOrderByCheckInDateDesc(Long guestId);
}
