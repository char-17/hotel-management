package com.hotel_management.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Setter
@Getter
@Entity
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /* Optimistic locking — prevents lost updates on concurrent modifications */
    @Version
    private Long version;

    private String firstName;
    private String lastName;
    private String username;
    /* WRITE_ONLY: password accepted on input (login/register) but never exposed in responses */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String email;
    private String gender;
    private Integer role;
    private LocalDate dateOfBirth;
}
