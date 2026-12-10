package com.hotel_management.service;

import com.hotel_management.dtoRequestResponse.LoginRequestDTO;
import com.hotel_management.dtoRequestResponse.LoginResponseDTO;
import com.hotel_management.exceptions.TooManyLoginAttemptsException;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
/* Uses UserRepository — LoginRepository was a duplicate and has been removed */
import com.hotel_management.repository.UserRepository;
import com.hotel_management.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginService {

    /* Wrong passwords allowed for one name from one address before sign-in pauses; any number used to be
       allowed, so a password could be guessed by trying */
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_WINDOW = Duration.ofMinutes(15);
    /* Bounds the memory an attacker can fill by trying many names */
    private static final int MAX_TRACKED = 10_000;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    /* Failures per name and address: the pause hits whoever guesses, while the real user signing in
       from another address is not locked out */
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    public LoginService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginResponseDTO login(LoginRequestDTO loginDTO, String clientAddress) {
        String key = String.valueOf(loginDTO.getUsername()).toLowerCase(Locale.ROOT) + "|" + clientAddress;
        refuseWhileLocked(key);

        LoginResponseDTO response = new LoginResponseDTO();
        Optional<User> userOptional = userRepository.findByUsername(loginDTO.getUsername());

        if (userOptional.isPresent()) {
            User user = userOptional.get();

            /* Verify hashed password matches */
            if (passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
                failures.remove(key);
                String role = UserRole.nameOf(user.getRole());
                response.setUsername(user.getUsername());
                response.setLoginStatus(true);
                /* Map the numeric role to a string so the frontend can use it for routing */
                response.setRole(role);
                /* Generate JWT so the client can authenticate subsequent requests */
                response.setToken(jwtUtil.generateToken(user.getUsername(), role));
                return response;
            }
        }

        /* User not found or password mismatch */
        recordFailure(key);
        response.setLoginStatus(false);
        return response;
    }

    private void refuseWhileLocked(String key) {
        Failures current = failures.get(key);
        Instant now = Instant.now();
        if (current != null && current.count() >= MAX_FAILURES && now.isBefore(current.until())) {
            long minutes = Math.max(1, Duration.between(now, current.until()).toMinutes() + 1);
            throw new TooManyLoginAttemptsException(
                    "Too many failed sign-ins. Try again in " + minutes + " minutes.");
        }
    }

    private void recordFailure(String key) {
        Instant now = Instant.now();
        if (failures.size() > MAX_TRACKED) {
            failures.values().removeIf(entry -> now.isAfter(entry.until()));
        }
        /* A failure after the window has passed starts a new count */
        failures.compute(key, (k, current) -> current == null || now.isAfter(current.until())
                ? new Failures(1, now.plus(LOCK_WINDOW))
                : new Failures(current.count() + 1, current.until()));
    }

    /* How many wrong passwords, and until when they count */
    private record Failures(int count, Instant until) {
    }
}
