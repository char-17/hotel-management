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
@RequestMapping("/api/staff")
/* Only admins can manage staff accounts */
@PreAuthorize("hasRole('ADMIN')")
public class StaffController {

    private final UserRepository userRepository;

    /* Constructor injection — replaces @Autowired field injection */
    public StaffController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /* Paginated staff list — e.g. GET /api/staff?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<User>> getAllStaff(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(userRepository.findByRole(UserRole.STAFF.getValue(), pageable));
    }

    @PostMapping
    public User createStaff(@Valid @RequestBody User user) {
        /* Force role to STAFF regardless of what was sent */
        user.setRole(UserRole.STAFF.getValue());
        return userRepository.save(user);
    }

    @PutMapping("/{id}")
    public User updateStaff(@PathVariable Long id, @Valid @RequestBody User userDetails) {
        User user = userRepository.findById(id).orElseThrow(() -> new MyResourceNotFoundException("Staff not found"));
        user.setFirstName(userDetails.getFirstName());
        user.setLastName(userDetails.getLastName());
        user.setUsername(userDetails.getUsername());
        user.setEmail(userDetails.getEmail());
        user.setGender(userDetails.getGender());
        user.setDateOfBirth(userDetails.getDateOfBirth());
        /* Role stays STAFF — don't allow role change via this endpoint */
        user.setRole(UserRole.STAFF.getValue());
        return userRepository.save(user);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStaff(@PathVariable Long id) {
        User user = userRepository.findById(id).orElseThrow(() -> new MyResourceNotFoundException("Staff not found"));
        userRepository.delete(user);
        return ResponseEntity.noContent().build();
    }
}
