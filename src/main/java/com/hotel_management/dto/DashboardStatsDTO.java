package com.hotel_management.dto;

import java.math.BigDecimal;

/* DTO for the admin dashboard — aggregated hotel statistics */
public class DashboardStatsDTO {

    private long totalRooms;
    private long availableRooms;
    private long occupiedRooms;
    private long dirtyRooms;
    private double occupancyRate;

    private long todayCheckIns;
    private long todayCheckOuts;

    private long activeReservations;
    private long pendingReservations;

    private BigDecimal totalRevenue;
    private BigDecimal pendingPayments;

    // Getters and setters

    public long getTotalRooms() { return totalRooms; }
    public void setTotalRooms(long totalRooms) { this.totalRooms = totalRooms; }

    public long getAvailableRooms() { return availableRooms; }
    public void setAvailableRooms(long availableRooms) { this.availableRooms = availableRooms; }

    public long getOccupiedRooms() { return occupiedRooms; }
    public void setOccupiedRooms(long occupiedRooms) { this.occupiedRooms = occupiedRooms; }

    public long getDirtyRooms() { return dirtyRooms; }
    public void setDirtyRooms(long dirtyRooms) { this.dirtyRooms = dirtyRooms; }

    public double getOccupancyRate() { return occupancyRate; }
    public void setOccupancyRate(double occupancyRate) { this.occupancyRate = occupancyRate; }

    public long getTodayCheckIns() { return todayCheckIns; }
    public void setTodayCheckIns(long todayCheckIns) { this.todayCheckIns = todayCheckIns; }

    public long getTodayCheckOuts() { return todayCheckOuts; }
    public void setTodayCheckOuts(long todayCheckOuts) { this.todayCheckOuts = todayCheckOuts; }

    public long getActiveReservations() { return activeReservations; }
    public void setActiveReservations(long activeReservations) { this.activeReservations = activeReservations; }

    public long getPendingReservations() { return pendingReservations; }
    public void setPendingReservations(long pendingReservations) { this.pendingReservations = pendingReservations; }

    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }

    public BigDecimal getPendingPayments() { return pendingPayments; }
    public void setPendingPayments(BigDecimal pendingPayments) { this.pendingPayments = pendingPayments; }
}
