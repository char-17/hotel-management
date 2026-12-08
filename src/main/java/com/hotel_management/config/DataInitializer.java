package com.hotel_management.config;

import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds default admin and manager users on startup if they don't already exist.
 * Ensures the system always has at least one user per critical role for local development.
 * Limited to the dev profile: these passwords are public, so such accounts must never exist in production.
 */
@Component
@Profile("dev")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        /* Seed admin user if not present — default credentials for local dev */
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setFirstName("System");
            admin.setLastName("Admin");
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setEmail("admin@hotel.local");
            admin.setRole(UserRole.ADMIN.getValue());
            userRepository.save(admin);
            /* Passwords are never written to the log */
            log.info("Seeded default admin user");
        }

        /* Seed manager user if not present — default credentials for local dev */
        if (userRepository.findByUsername("manager").isEmpty()) {
            User manager = new User();
            manager.setFirstName("Hotel");
            manager.setLastName("Manager");
            manager.setUsername("manager");
            manager.setPassword(passwordEncoder.encode("manager123"));
            manager.setEmail("manager@hotel.local");
            manager.setRole(UserRole.MANAGER.getValue());
            userRepository.save(manager);
            log.info("Seeded default manager user");
        }
    }
}
