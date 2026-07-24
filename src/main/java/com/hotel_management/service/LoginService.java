package com.hotel_management.service;

import com.hotel_management.dtoRequestResponse.LoginRequestDTO;
import com.hotel_management.dtoRequestResponse.LoginResponseDTO;
import com.hotel_management.model.User;
import com.hotel_management.model.enums.UserRole;
/* Uses UserRepository — LoginRepository was a duplicate and has been removed */
import com.hotel_management.repository.UserRepository;
import com.hotel_management.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LoginService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Autowired
    public LoginService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginResponseDTO login(LoginRequestDTO loginDTO) {
        LoginResponseDTO response = new LoginResponseDTO();

        Optional<User> userOptional = userRepository.findByUsername(loginDTO.getUsername());

        if (userOptional.isPresent()) {
            User user = userOptional.get();

            /* Verify hashed password matches */
            if (passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
                String role = mapRoleToString(user.getRole());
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
        response.setLoginStatus(false);
        return response;
    }

    /* Convert integer role value to lowercase string for frontend consumption */
    private String mapRoleToString(Integer role) {
        if (role == null) return "client";
        for (UserRole ur : UserRole.values()) {
            if (ur.getValue() == role) {
                return ur.name().toLowerCase();
            }
        }
        return "client";
    }
}