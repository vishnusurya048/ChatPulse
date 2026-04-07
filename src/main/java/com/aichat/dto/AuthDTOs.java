package com.aichat.dto;

import jakarta.validation.constraints.*;

public class AuthDTOs {

    // ── RegisterRequest ───────────────────────────────────────────────────────

    public static class RegisterRequest {
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 50, message = "Username must be 3-50 characters")
        @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "Username may only contain letters, numbers, and underscores")
        private String username;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 100)
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        private String password;

        public RegisterRequest() {}

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    // ── LoginRequest ──────────────────────────────────────────────────────────

    public static class LoginRequest {
        @NotBlank(message = "Username is required")
        private String username;

        @NotBlank(message = "Password is required")
        private String password;

        public LoginRequest() {}

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    // ── AuthResponse ──────────────────────────────────────────────────────────

    public static class AuthResponse {
        private String token;
        private String username;
        private String email;
        private String role;
        private long expiresIn;

        public AuthResponse() {}

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public long getExpiresIn() { return expiresIn; }
        public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private String token, username, email, role;
            private long expiresIn;

            public Builder token(String token) { this.token = token; return this; }
            public Builder username(String username) { this.username = username; return this; }
            public Builder email(String email) { this.email = email; return this; }
            public Builder role(String role) { this.role = role; return this; }
            public Builder expiresIn(long expiresIn) { this.expiresIn = expiresIn; return this; }

            public AuthResponse build() {
                AuthResponse r = new AuthResponse();
                r.token = token; r.username = username;
                r.email = email; r.role = role; r.expiresIn = expiresIn;
                return r;
            }
        }
    }
}
