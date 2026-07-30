package com.hotel_management.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long employeeId;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    private String firstName;
    private String lastName;
    private String role;
    private String email;
    private String phone;
    /* BigDecimal for monetary values — prevents floating-point rounding errors */
    private BigDecimal salary;
}
