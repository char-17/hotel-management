package com.hotel_management.service;

import com.hotel_management.exceptions.MyResourceNotFoundException;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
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

    @Transactional(readOnly = true)
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Transactional
    public User updateUser(Long id, User updatedUser, String actingUsername) {
        /* Same role check as sign-up: 99 or no role was stored and the account then acted as a client */
        UserRole.of(updatedUser.getRole());
        return userRepository.findById(id).map(existingUser -> {
            VersionCheck.requireCurrent(updatedUser.getVersion(), existingUser.getVersion());
            /* Taking the admin role away is as final as deleting the account; checked before anything changes */
            if (isAdmin(existingUser.getRole()) && !isAdmin(updatedUser.getRole())) {
                requireRemovableAdmin(existingUser, actingUsername);
            }

            /* Check if username is being changed and ensure uniqueness */
            if (!existingUser.getUsername().equals(updatedUser.getUsername())) {
                if (userRepository.existsByUsernameAndIdNot(updatedUser.getUsername(), id)) {
                    /* IllegalArgumentException is answered with 400; a bare RuntimeException became 500 on /api/staff */
                    throw new IllegalArgumentException("Username '" + updatedUser.getUsername() + "' is already taken.");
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
    public void deleteUser(Long id, String actingUsername) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new MyResourceNotFoundException("User not found with id: " + id));
        if (isAdmin(user.getRole())) {
            requireRemovableAdmin(user, actingUsername);
        }
        userRepository.delete(user);
    }

    /* 404 unless the id is a staff account, so the staff endpoint cannot reach admins or other users */
    @Transactional(readOnly = true)
    public void requireStaff(Long id) {
        userRepository.findById(id)
                .filter(user -> Integer.valueOf(UserRole.STAFF.getValue()).equals(user.getRole()))
                .orElseThrow(() -> new MyResourceNotFoundException("Staff member not found with id: " + id));
    }

    private static boolean isAdmin(Integer role) {
        return Integer.valueOf(UserRole.ADMIN.getValue()).equals(role);
    }

    /* The admin panel must never be left without anyone able to open it: no admin removes their own
       access, and the last admin cannot be removed by anybody */
    private void requireRemovableAdmin(User admin, String actingUsername) {
        if (admin.getUsername().equals(actingUsername)) {
            throw new IllegalArgumentException("You cannot delete your own account or give up your own admin role");
        }
        if (userRepository.countByRole(UserRole.ADMIN.getValue()) <= 1) {
            throw new IllegalArgumentException("This is the only administrator; make another one first");
        }
    }
}
