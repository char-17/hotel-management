package com.hotel_management.controller;

import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

/* Uses UserService instead of UserRepository — proper service-layer delegation */
@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasRole('ADMIN')")
public class StaffController {

    private final UserService userService;

    /* Inject UserService — fixes the service-layer bypass anti-pattern */
    public StaffController(UserService userService) {
        this.userService = userService;
    }

    /* Paginated staff list — e.g. GET /api/staff?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<User>> getAllStaff(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(userService.getUsersByRole(UserRole.STAFF.getValue(), pageable));
    }

    @PostMapping
    public User createStaff(@Valid @RequestBody User user) {
        /* Force role to STAFF regardless of what was sent */
        user.setRole(UserRole.STAFF.getValue());
        return userService.createUser(user);
    }

    @PutMapping("/{id}")
    public User updateStaff(@PathVariable Long id, @Valid @RequestBody User userDetails) {
        /* Force role to STAFF — don't allow role change via this endpoint */
        userDetails.setRole(UserRole.STAFF.getValue());
        return userService.updateUser(id, userDetails);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStaff(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
