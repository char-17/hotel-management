package com.hotel_management.service;

import com.hotel_management.dto.DashboardStatsDTO;
import com.hotel_management.model.ReservationStatus;
import com.hotel_management.model.RoomStatus;
import com.hotel_management.repository.InvoiceRepository;
import com.hotel_management.repository.ReservationRepository;
import com.hotel_management.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/* Aggregates hotel statistics for the admin/manager dashboard */
@Service
public class DashboardService {

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final InvoiceRepository invoiceRepository;

    public DashboardService(RoomRepository roomRepository,
                            ReservationRepository reservationRepository,
                            InvoiceRepository invoiceRepository) {
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatsDTO getStats() {
        DashboardStatsDTO stats = new DashboardStatsDTO();
        LocalDate today = LocalDate.now();

        /* Room counts by status */
        long totalRooms = roomRepository.count();
        long available = roomRepository.countByRoomStatus(RoomStatus.AVAILABLE);
        long occupied = roomRepository.countByRoomStatus(RoomStatus.OCCUPIED);
        long dirty = roomRepository.countByRoomStatus(RoomStatus.DIRTY);

        stats.setTotalRooms(totalRooms);
        stats.setAvailableRooms(available);
        stats.setOccupiedRooms(occupied);
        stats.setDirtyRooms(dirty);
        stats.setOccupancyRate(totalRooms > 0
                ? (double) occupied / totalRooms * 100.0
                : 0.0);

        /* Today's expected check-ins — enum-based status query */
        /* Everyone due today who has not arrived; unconfirmed bookings were left out of the figure */
        stats.setTodayCheckIns(reservationRepository.countByCheckInDateAndStatusIn(today,
                List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED)));

        /* Today's expected check-outs — enum-based status query */
        stats.setTodayCheckOuts(
                reservationRepository.countByCheckOutDateAndStatus(today, ReservationStatus.CHECKED_IN));

        /* Reservation counts — enum-based status queries */
        stats.setActiveReservations(
                reservationRepository.countByStatus(ReservationStatus.CHECKED_IN));
        /* "Pending" means not yet confirmed; confirmed bookings were counted here as well */
        stats.setPendingReservations(reservationRepository.countByStatus(ReservationStatus.PENDING));

        /* Revenue from invoices */
        stats.setTotalRevenue(invoiceRepository.sumPaidAmount());
        stats.setPendingPayments(invoiceRepository.sumPendingAmount());

        return stats;
    }
}
