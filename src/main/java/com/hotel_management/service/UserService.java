package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.User;
import com.hotel_management.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /* Constructor injection — replaces @Autowired field injection */
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /* Paginated list of all users */
    @Transactional(readOnly = true)
    public Page<User> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    /* Paginated list filtered by role — used by StaffController etc. */
    @Transactional(readOnly = true)
    public Page<User> getUsersByRole(int role, Pageable pageable) {
        return userRepository.findByRole(role, pageable);
    }

    /* Create a new user with encoded password — used by StaffController */
    @Transactional
    public User createUser(User user) {
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Transactional
    public User updateUser(Long id, User updatedUser) {
        return userRepository.findById(id).map(existingUser -> {
            /* Check if username is being changed and ensure uniqueness */
            if (!existingUser.getUsername().equals(updatedUser.getUsername())) {
                if (userRepository.existsByUsernameAndIdNot(updatedUser.getUsername(), id)) {
                    throw new RuntimeException("Username '" + updatedUser.getUsername() + "' is already taken.");
                }
                existingUser.setUsername(updatedUser.getUsername());
            }

            /* Only update password if a new one is provided; BCrypt-encode it */
            if (updatedUser.getPassword() != null && !updatedUser.getPassword().isEmpty()) {
                existingUser.setPassword(passwordEncoder.encode(updatedUser.getPassword()));
            }
            existingUser.setFirstName(updatedUser.getFirstName());
            existingUser.setLastName(updatedUser.getLastName());
            existingUser.setEmail(updatedUser.getEmail());
            existingUser.setGender(updatedUser.getGender());
            existingUser.setDateOfBirth(updatedUser.getDateOfBirth());
            existingUser.setRole(updatedUser.getRole());

            return userRepository.save(existingUser);
        }).orElseThrow(() -> new MyResourceNotFoundException("User not found with id: " + id));
    }

    /* Throw exception instead of returning boolean — consistent with other services */
    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new MyResourceNotFoundException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }
}
