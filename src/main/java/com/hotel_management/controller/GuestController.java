package com.hotel_management.controller;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
/* Standardized: /api/guests — was /api/auth/guests */
@RequestMapping("/api/guests")
/* Admins and managers can manage guest records */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class GuestController {
    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public List<User> getAllGuests() {
        return userRepository.findByRole(UserRole.GUEST.getValue());
    }

    /* Fixed: was /api/auth/create_guest — now relative to class-level /api/guests */
    @PostMapping
    public User createGuest(@RequestBody User user) {
        user.setRole(UserRole.GUEST.getValue());
        return userRepository.save(user);
    }

    /* Fixed: update now preserves all User fields instead of only username/password */
    @PutMapping("/{id}")
    public User updateGuest(@PathVariable Long id, @RequestBody User userDetails) {
        User user = userRepository.findById(id).orElseThrow(() -> new MyResourceNotFoundException("Guest not found"));
        user.setFirstName(userDetails.getFirstName());
        user.setLastName(userDetails.getLastName());
        user.setUsername(userDetails.getUsername());
        user.setEmail(userDetails.getEmail());
        user.setGender(userDetails.getGender());
        user.setDateOfBirth(userDetails.getDateOfBirth());
        /* Role stays GUEST — don't allow role change via this endpoint */
        user.setRole(UserRole.GUEST.getValue());
        return userRepository.save(user);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteGuest(@PathVariable Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new MyResourceNotFoundException("Guest not found"));
        userRepository.delete(user);
        return ResponseEntity.ok().build();
    }
}
