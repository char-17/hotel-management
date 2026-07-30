package com.hotel_management.controller;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
/* Standardized: /api/guests — was /api/auth/guests */
@RequestMapping("/api/guests")
/* Admins and managers can manage guest records */
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class GuestController {

    private final UserRepository userRepository;

    /* Constructor injection — replaces @Autowired field injection */
    public GuestController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /* Paginated guests list — e.g. GET /api/guests?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<User>> getAllGuests(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(userRepository.findByRole(UserRole.GUEST.getValue(), pageable));
    }

    @PostMapping
    public User createGuest(@Valid @RequestBody User user) {
        /* Force role to GUEST regardless of what was sent */
        user.setRole(UserRole.GUEST.getValue());
        return userRepository.save(user);
    }

    @PutMapping("/{id}")
    public User updateGuest(@PathVariable Long id, @Valid @RequestBody User userDetails) {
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
    public ResponseEntity<Void> deleteGuest(@PathVariable Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new MyResourceNotFoundException("Guest not found"));
        userRepository.delete(user);
        return ResponseEntity.noContent().build();
    }
}
