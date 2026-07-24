package com.hotel_management.service;


import com.hotel_management.model.User;
import com.hotel_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Get all users
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Find user by username
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public User updateUser(Long id, User updatedUser) {
        return userRepository.findById(id).map(existingUser -> {
            // Check if username is being changed
            if (!existingUser.getUsername().equals(updatedUser.getUsername())) {
                // Ensure new username isn't taken by another user
                if (userRepository.existsByUsernameAndIdNot(updatedUser.getUsername(), id)) {
                    throw new RuntimeException("Username '" + updatedUser.getUsername() + "' is already taken.");
                }
                existingUser.setUsername(updatedUser.getUsername());
            }

            // Update remaining fields
            // Only update password if a new one is provided; BCrypt-encode it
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
        }).orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    // Delete user by id
    public boolean deleteUser(Long id) {
        if (userRepository.existsById(id)) {
            userRepository.deleteById(id);
            return true;
        } else {
            return false;
        }
    }
}
