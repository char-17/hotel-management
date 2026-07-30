package com.hotel_management.service;

import com.hotel_management.dto.OccupancyReportDTO;
import com.hotel_management.dto.RevenueReportDTO;
import com.hotel_management.model.Reservation;
import com.hotel_management.model.ReservationStatus;
import com.hotel_management.repository.InvoiceRepository;
import com.hotel_management.repository.ReservationRepository;
import com.hotel_management.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/* Generates reports: occupancy, revenue by period, guest history */
@Service
public class ReportService {

    private final RoomRepository roomRepository;
    private final ReservationRepository reservationRepository;
    private final InvoiceRepository invoiceRepository;

    public ReportService(RoomRepository roomRepository,
                         ReservationRepository reservationRepository,
                         InvoiceRepository invoiceRepository) {
        this.roomRepository = roomRepository;
        this.reservationRepository = reservationRepository;
        this.invoiceRepository = invoiceRepository;
    }

    /* Occupancy report: calculates the percentage of room-nights occupied in a date range.
       A "room-night" is one room for one night. If the hotel has 10 rooms and the range is 7 days,
       total room-nights = 70. Occupied room-nights come from reservations that were checked-in/out. */
    @Transactional(readOnly = true)
    public OccupancyReportDTO getOccupancyReport(LocalDate from, LocalDate to) {
        validateDateRange(from, to);

        long totalRooms = roomRepository.count();
        long days = ChronoUnit.DAYS.between(from, to);
        if (days <= 0) days = 1;

        long totalRoomNights = totalRooms * days;

        /* Count occupied room-nights — only CHECKED_IN and CHECKED_OUT reservations count as stays */
        List<Reservation> stays = reservationRepository.findStaysByDateRange(from, to,
                List.of(ReservationStatus.CHECKED_IN, ReservationStatus.CHECKED_OUT));
        long occupiedRoomNights = 0;
        for (Reservation stay : stays) {
            /* Clamp the stay to the report date range */
            LocalDate stayStart = stay.getCheckInDate().isBefore(from) ? from : stay.getCheckInDate();
            LocalDate stayEnd = stay.getCheckOutDate().isAfter(to) ? to : stay.getCheckOutDate();
            long nights = ChronoUnit.DAYS.between(stayStart, stayEnd);
            if (nights > 0) {
                occupiedRoomNights += nights;
            }
        }

        OccupancyReportDTO report = new OccupancyReportDTO();
        report.setTotalRooms(totalRooms);
        report.setTotalRoomNights(totalRoomNights);
        report.setOccupiedRoomNights(occupiedRoomNights);
        report.setOccupancyRate(totalRoomNights > 0
                ? (double) occupiedRoomNights / totalRoomNights * 100.0
                : 0.0);
        return report;
    }

    /* Revenue report: daily breakdown of paid invoice amounts for a date range */
    @Transactional(readOnly = true)
    public List<RevenueReportDTO> getRevenueReport(LocalDate from, LocalDate to) {
        validateDateRange(from, to);

        List<Object[]> rows = invoiceRepository.revenueByDateRange(from, to);
        return rows.stream()
                .map(row -> new RevenueReportDTO(
                        (LocalDate) row[0],
                        (BigDecimal) row[1],
                        (Long) row[2]))
                .collect(Collectors.toList());
    }

    /* Total revenue for a date range — single number */
    @Transactional(readOnly = true)
    public BigDecimal getTotalRevenue(LocalDate from, LocalDate to) {
        validateDateRange(from, to);
        return invoiceRepository.sumPaidAmountBetween(from, to);
    }

    /* Guest history: all reservations for a specific guest, newest first */
    @Transactional(readOnly = true)
    public List<Reservation> getGuestHistory(Long guestId) {
        return reservationRepository.findByGuestGuestIDOrderByCheckInDateDesc(guestId);
    }

    private void validateDateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Both 'from' and 'to' dates are required");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' date must be before or equal to 'to' date");
        }
    }
}
