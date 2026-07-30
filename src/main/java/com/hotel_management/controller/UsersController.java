package com.hotel_management.controller;

import com.hotel_management.model.User;
import com.hotel_management.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
/* Standardized: /api/users — was /api/auth with /users subpaths */
@RequestMapping("/api/users")
/* Only admins can manage user accounts */
@PreAuthorize("hasRole('ADMIN')")
public class UsersController {

    private final UserService userService;

    /* Constructor injection — replaces @Autowired field injection */
    public UsersController(UserService userService) {
        this.userService = userService;
    }

    /* Paginated users list — e.g. GET /api/users?page=0&size=20&sort=username */
    @GetMapping
    public ResponseEntity<Page<User>> getAllUsers(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(userService.getAllUsers(pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @Valid @RequestBody User user) {
        try {
            User updated = userService.updateUser(id, user);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            String message = e.getMessage();

            /* Distinguish between validation errors (400) and not-found (404) */
            if (message.contains("Username")) {
                return ResponseEntity.badRequest().body("A user with this username already exists");
            }
            if (message.contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User with ID " + id + " not found");
            }

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error updating user");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        /* Service throws MyResourceNotFoundException if not found — GlobalExceptionHandler returns 404 */
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
