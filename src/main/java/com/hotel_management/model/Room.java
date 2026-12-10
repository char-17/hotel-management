package com.hotel_management.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/* The validation rules below are checked where a request enters (@Valid), so the API refuses an empty
   or negative room with the reason instead of storing it */
@Entity
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /* Two rooms with one number cannot be told apart at the desk; unique in the database as well */
    @NotBlank(message = "Room number is required")
    @Column(unique = true)
    private String roomNumber;
    @NotBlank(message = "Room type is required")
    private String roomType;
    @Min(value = 1, message = "Capacity must be at least 1")
    private int capacity;
    /* BigDecimal prevents floating-point rounding errors in monetary calculations */
    @NotNull(message = "Price is required")
    @PositiveOrZero(message = "Price cannot be negative")
    private BigDecimal roomPrice;

    /* Enum stored as string in DB for readability; defaults to AVAILABLE */
    @NotNull(message = "Room status is required")
    @Enumerated(EnumType.STRING)
    private RoomStatus roomStatus = RoomStatus.AVAILABLE;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    //getters setters


    public int getCapacity() {return capacity;}

    public void setCapacity(int capacity) {this.capacity = capacity;}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String roomType) {
        this.roomType = roomType;
    }

    public BigDecimal getRoomPrice() {
        return roomPrice;
    }

    public void setRoomPrice(BigDecimal roomPrice) {
        this.roomPrice = roomPrice;
    }

    public RoomStatus getRoomStatus() {
        return roomStatus;
    }

    public void setRoomStatus(RoomStatus status) {
        this.roomStatus = status;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
