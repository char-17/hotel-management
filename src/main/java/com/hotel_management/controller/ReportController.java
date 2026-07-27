package com.hotel_management.controller;

import com.hotel_management.dto.OccupancyReportDTO;
import com.hotel_management.dto.RevenueReportDTO;
import com.hotel_management.model.Reservation;
import com.hotel_management.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/* Reports endpoints — occupancy, revenue, guest history */
@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /* GET /api/reports/occupancy?from=2026-07-01&to=2026-07-31 */
    @GetMapping("/occupancy")
    public ResponseEntity<OccupancyReportDTO> occupancyReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.getOccupancyReport(from, to));
    }

    /* GET /api/reports/revenue?from=2026-07-01&to=2026-07-31 — daily breakdown */
    @GetMapping("/revenue")
    public ResponseEntity<List<RevenueReportDTO>> revenueReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.getRevenueReport(from, to));
    }

    /* GET /api/reports/revenue/total?from=2026-07-01&to=2026-07-31 — single total */
    @GetMapping("/revenue/total")
    public ResponseEntity<BigDecimal> totalRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.getTotalRevenue(from, to));
    }

    /* GET /api/reports/guest-history/{guestId} — all stays for a guest */
    @GetMapping("/guest-history/{guestId}")
    public ResponseEntity<List<Reservation>> guestHistory(@PathVariable Long guestId) {
        return ResponseEntity.ok(reportService.getGuestHistory(guestId));
    }
}
