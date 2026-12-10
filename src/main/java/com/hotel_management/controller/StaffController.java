package com.hotel_management.controller;

import com.hotel_management.dtoRequestResponse.UserRegisterRequestDTO;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.service.RegistrationService;
import com.hotel_management.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

/* Uses UserService instead of UserRepository — proper service-layer delegation */
@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasRole('ADMIN')")
public class StaffController {

    private final UserService userService;
    private final RegistrationService registrationService;

    /* Inject UserService — fixes the service-layer bypass anti-pattern */
    public StaffController(UserService userService, RegistrationService registrationService) {
        this.userService = userService;
        this.registrationService = registrationService;
    }

    /* Paginated staff list — e.g. GET /api/staff?page=0&size=20 */
    @GetMapping
    public ResponseEntity<Page<User>> getAllStaff(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(userService.getUsersByRole(UserRole.STAFF.getValue(), pageable));
    }

    @PostMapping
    public User createStaff(@Valid @RequestBody UserRegisterRequestDTO request) {
        /* Same request class and service as sign-up, so a staff account obeys the same rules: name and
           password required, name not taken. The separate path that was here checked none of them */
        request.setRole(UserRole.STAFF.getValue());
        return registrationService.registerNewUser(request);
    }

    @PutMapping("/{id}")
    public User updateStaff(@PathVariable Long id, @Valid @RequestBody User userDetails,
                            Authentication authentication) {
        /* Staff accounts only: with an admin's id this call used to turn the admin into staff */
        userService.requireStaff(id);
        /* Force role to STAFF — don't allow role change via this endpoint */
        userDetails.setRole(UserRole.STAFF.getValue());
        return userService.updateUser(id, userDetails, authentication.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStaff(@PathVariable Long id, Authentication authentication) {
        userService.requireStaff(id);
        userService.deleteUser(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
