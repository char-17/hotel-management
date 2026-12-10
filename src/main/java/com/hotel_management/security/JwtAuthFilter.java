package com.hotel_management.security;

import com.hotel_management.model.enums.UserRole;
import com.hotel_management.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/* Intercepts every request, extracts the Bearer token, validates it,
   and populates the SecurityContext so downstream filters/controllers see an authenticated user */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtAuthFilter(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        /* Only process requests that carry a Bearer token */
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            if (jwtUtil.isTokenValid(token)) {
                /* Rights come from the account as it is now, not from the role written into the token at
                   sign-in: a deleted account is answered with 401 at once, and a demoted one loses its
                   rights at once instead of keeping them for up to an hour. The token's role only guides
                   the web client's menus */
                userRepository.findByUsername(jwtUtil.extractUsername(token)).ifPresent(user -> {
                    String role = UserRole.nameOf(user.getRole());
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            user.getUsername(),
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                    );
                    /* A fresh context, as Spring Security advises: changing the shared one in place can
                       leak this sign-in into whatever else holds that context */
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(authToken);
                    SecurityContextHolder.setContext(context);
                });
            }
        }

        filterChain.doFilter(request, response);
    }
}
