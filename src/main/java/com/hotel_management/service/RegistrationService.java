package com.hotel_management.service;

import com.hotel_management.dtoRequestResponse.UserRegisterRequestDTO;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Optional;


@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /* Constructor injection */
    public RegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User registerNewUser(UserRegisterRequestDTO registrationDTO) {
        /* Validate that the role value maps to a valid UserRole enum entry */
        validateRole(registrationDTO.getRole());

        User user = new User();
        user.setLastName(registrationDTO.getLastName());
        /* Use actual firstName from the registration form */
        user.setFirstName(registrationDTO.getFirstName());
        user.setUsername(registrationDTO.getUsername());
        user.setPassword(passwordEncoder.encode(registrationDTO.getPassword()));
        user.setEmail(registrationDTO.getEmail());
        user.setRole(registrationDTO.getRole());
        user.setGender(registrationDTO.getGender());
        user.setDateOfBirth(registrationDTO.getDateOfBirth());
        return userRepository.save(user);
    }

    /* Reject role values that don't match any UserRole enum entry */
    private void validateRole(Integer role) {
        if (role == null) {
            throw new IllegalArgumentException("Role is required");
        }
        boolean valid = Arrays.stream(UserRole.values())
                .anyMatch(ur -> ur.getValue() == role);
        if (!valid) {
            throw new IllegalArgumentException("Invalid role value: " + role);
        }
    }


    /* Check if a username is already taken — returns true if it exists (regardless of password) */
    public Boolean checkIfUsernameExist(UserRegisterRequestDTO registrationDTO) {
        return userRepository.findByUsername(registrationDTO.getUsername()).isPresent();
    }

}
