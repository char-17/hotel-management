package com.hotel_management.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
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

    /* A guest record without a name was accepted and could not be found again */
    @NotBlank(message = "First name is required")
    private String firstName;
    @NotBlank(message = "Last name is required")
    private String lastName;
    /* Optional (walk-in guests), but a given address must be one */
    @Email(message = "Email must be valid")
    private String email;
    private String phone;
    private String address;
    /* LocalDate instead of String — proper date handling and JPA column mapping */
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    /* Passport/visa tracking for international guests */
    private String nationality;

    /* Check-in verification — passport or ID number */
    private String passportNumber;

    /* Staff notes: VIP status, allergies, special requests */
    @Column(length = 1000)
    private String notes;
}
