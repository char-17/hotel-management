package com.hotel_management.dto;

/* DTO for occupancy report — occupancy for a given period */
public class OccupancyReportDTO {

    private long totalRooms;
    private long totalRoomNights;
    private long occupiedRoomNights;
    private double occupancyRate;

    public long getTotalRooms() { return totalRooms; }
    public void setTotalRooms(long totalRooms) { this.totalRooms = totalRooms; }

    public long getTotalRoomNights() { return totalRoomNights; }
    public void setTotalRoomNights(long totalRoomNights) { this.totalRoomNights = totalRoomNights; }

    public long getOccupiedRoomNights() { return occupiedRoomNights; }
    public void setOccupiedRoomNights(long occupiedRoomNights) { this.occupiedRoomNights = occupiedRoomNights; }

    public double getOccupancyRate() { return occupancyRate; }
    public void setOccupancyRate(double occupancyRate) { this.occupancyRate = occupancyRate; }
}
