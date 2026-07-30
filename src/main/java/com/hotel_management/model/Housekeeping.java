package com.hotel_management.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
public class Housekeeping {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    /* Fixed typo: was houskeepingId */
    private Long housekeepingId;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    /* LocalDate instead of java.util.Date */
    private LocalDate taskDate;
    private String taskDescription;
    /* Enum stored as string in DB — compile-time safety for housekeeping workflow */
    @Enumerated(EnumType.STRING)
    private HousekeepingStatus status = HousekeepingStatus.PENDING;

    @ManyToOne
    @JoinColumn(name = "roomId")
    private Room room;

    @ManyToOne
    @JoinColumn(name = "employeeId")
    private Employee employee;
}
