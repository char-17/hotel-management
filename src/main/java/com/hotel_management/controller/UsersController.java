package com.hotel_management.controller;

import com.hotel_management.model.User;
import com.hotel_management.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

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

    /* Refusals reach GlobalExceptionHandler (400 with the reason, 404 for an unknown id). The try/catch
       that was here guessed the status from the message text and would have answered the rest with 500 */
    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id, @Valid @RequestBody User user,
                                           Authentication authentication) {
        return ResponseEntity.ok(userService.updateUser(id, user, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication authentication) {
        /* Service throws MyResourceNotFoundException if not found — GlobalExceptionHandler returns 404 */
        userService.deleteUser(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
