package com.hotel_management.repository;

import com.hotel_management.model.Reservation;
import com.hotel_management.model.ReservationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /* A room or guest with reservations is kept: deleting it failed in the database with a 500 */
    boolean existsByRoomId(Long roomId);

    boolean existsByGuestGuestID(Long guestId);

    /* Whether a guest is in the room right now; a second check-in into it is refused */
    boolean existsByRoomIdAndStatus(Long roomId, ReservationStatus status);

    /* Find reservations that overlap with the given date range for a specific room.
       Two ranges overlap when: existingCheckIn < newCheckOut AND newCheckIn < existingCheckOut.
       Excludes reservations whose status frees the room (cancelled, no-show): a no-show used to keep
       blocking the room for its whole stay */
    @Query("SELECT r FROM Reservation r WHERE r.room.id = :roomId " +
            "AND r.checkInDate < :checkOut AND r.checkOutDate > :checkIn " +
            "AND (r.status IS NULL OR r.status NOT IN :freeingStatuses)")
    List<Reservation> findOverlapping(@Param("roomId") Long roomId,
                                      @Param("checkIn") LocalDate checkIn,
                                      @Param("checkOut") LocalDate checkOut,
                                      @Param("freeingStatuses") Collection<ReservationStatus> freeingStatuses);

    /* Same query but excludes a specific reservation (used during updates) */
    @Query("SELECT r FROM Reservation r WHERE r.room.id = :roomId " +
            "AND r.reservationId <> :excludeId " +
            "AND r.checkInDate < :checkOut AND r.checkOutDate > :checkIn " +
            "AND (r.status IS NULL OR r.status NOT IN :freeingStatuses)")
    List<Reservation> findOverlappingExcluding(@Param("roomId") Long roomId,
                                               @Param("checkIn") LocalDate checkIn,
                                               @Param("checkOut") LocalDate checkOut,
                                               @Param("excludeId") Long excludeId,
                                               @Param("freeingStatuses") Collection<ReservationStatus> freeingStatuses);

    /* Paginated filter by status — enum-based, no case sensitivity needed */
    Page<Reservation> findByStatus(ReservationStatus status, Pageable pageable);

    /* Count reservations by status — used for dashboard */
    long countByStatus(ReservationStatus status);

    /* Today's expected arrivals: every booking due today that has not arrived, confirmed or not */
    long countByCheckInDateAndStatusIn(LocalDate checkInDate, Collection<ReservationStatus> statuses);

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
