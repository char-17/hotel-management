package com.hotel_management.controller;

import com.hotel_management.dtoRequestResponse.LoginRequestDTO;
import com.hotel_management.dtoRequestResponse.LoginResponseDTO;
import com.hotel_management.dtoRequestResponse.UserRegisterRequestDTO;
import com.hotel_management.dtoRequestResponse.UserRegisterResponseDTO;
import com.hotel_management.model.enums.UserRole;
import com.hotel_management.service.LoginService;
import com.hotel_management.service.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
/* CORS handled globally by WebConfig — per-controller @CrossOrigin removed */
public class AuthController {


    private final RegistrationService userRegistrationService;
    private final LoginService loginService;

    public AuthController(RegistrationService userRegistrationService, LoginService loginService) {
        this.userRegistrationService = userRegistrationService;
        this.loginService = loginService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserRegisterResponseDTO> registerUser(@Valid @RequestBody UserRegisterRequestDTO request,
                                                                Authentication authentication) {

        /* This endpoint is public, but the admin screen also creates users through it. Only a signed-in
           admin may choose the role; everyone else gets CLIENT, which opens no hotel data. A stranger who
           signed up as STAFF could read salaries and guests' passport numbers */
        boolean callerIsAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!callerIsAdmin) {
            request.setRole(UserRole.CLIENT.getValue());
        }

        /* Register the new user and build the response (password excluded for security). Missing fields
           are rejected by @Valid and a taken name by the service, both answered with 400 */
        userRegistrationService.registerNewUser(request);
        UserRegisterResponseDTO response = new UserRegisterResponseDTO();
        response.setUsername(request.getUsername());
        response.setFirstName(request.getFirstName());
        response.setLastName(request.getLastName());
        response.setEmail(request.getEmail());
        response.setRole(request.getRole());
        response.setDateOfBirth(request.getDateOfBirth());
        response.setGender(request.getGender());
        response.setRegistrationErrorMessage("Registration successful!");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginDTO,
                                                  HttpServletRequest request) {
        /* The caller's address is part of the key for the wrong-password pause */
        return ResponseEntity.ok(loginService.login(loginDTO, request.getRemoteAddr()));
    }
}

