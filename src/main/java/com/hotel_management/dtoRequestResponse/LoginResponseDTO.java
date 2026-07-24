package com.hotel_management.dtoRequestResponse;

/* Login response — never exposes password to the client */
public class LoginResponseDTO {
    private String username;
    private boolean loginStatus;
    /* User role returned on successful login so the frontend can route by role */
    private String role;
    /* JWT token returned on successful login for authenticating subsequent requests */
    private String token;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public boolean isLoginStatus() {
        return loginStatus;
    }

    public void setLoginStatus(boolean loginStatus) {
        this.loginStatus = loginStatus;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}