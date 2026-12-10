package com.hotel_management.service;

import com.hotel_management.dtoRequestResponse.UserRegisterRequestDTO;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /* Constructor injection */
    public RegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /* The only place an account is created: sign-up and the staff screen both come here, so the
       same rules hold for both */
    @Transactional
    public User registerNewUser(UserRegisterRequestDTO registrationDTO) {
        /* Two accounts with one name would leave that name unable to sign in */
        if (userRepository.existsByUsername(registrationDTO.getUsername())) {
            throw new IllegalArgumentException("Username already exists in the system, choose another one!");
        }
        /* Validate that the role value maps to a valid UserRole enum entry */
        UserRole.of(registrationDTO.getRole());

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
}
