package com.hotel_management.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
public class Guest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long guestID;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String address;
    /* LocalDate instead of String — proper date handling and JPA column mapping */
    private LocalDate dateOfBirth;
}
