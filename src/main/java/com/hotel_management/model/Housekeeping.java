package com.hotel_management.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
    @NotNull(message = "Task date is required")
    private LocalDate taskDate;
    @NotBlank(message = "Task description is required")
    private String taskDescription;
    /* Enum stored as string in DB — compile-time safety for housekeeping workflow */
    @NotNull(message = "Task status is required")
    @Enumerated(EnumType.STRING)
    private HousekeepingStatus status = HousekeepingStatus.PENDING;

    @ManyToOne
    @JoinColumn(name = "roomId")
    private Room room;

    /* Tasks show only who does them. Housekeeping is open to staff, who could read every colleague's
       salary and contact details here; managers still see them on the employees page */
    @JsonIgnoreProperties({"salary", "email", "phone"})
    @ManyToOne
    @JoinColumn(name = "employeeId")
    private Employee employee;
}
