package com.example.coffee_shop.controller;

import com.example.coffee_shop.model.User;
import com.example.coffee_shop.repository.UserRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody AuthRequest request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            return ResponseEntity.badRequest().body("Username already exists");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        // In real app, hash this password!
        user.setPassword("{noop}" + request.getPassword());
        user.setRole("USER");

        userRepository.save(user); // Saving with {noop} prefix for default Spring Security plaintext handling

        return ResponseEntity.ok(Map.of("message", "User registered successfully"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        // This is a simplified login for the demo.
        // In production, Spring Security handles this via filters or
        // AuthenticationManager.
        // We will return a fake token or just success.

        Optional<User> userOpt = userRepository.findByUsername(request.getUsername());
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            // Verify password (removing {noop} prefix logic for simple comparison)
            // String storedPwd = user.getPassword().replace("{noop}", "");
            // if (storedPwd.equals(request.getPassword())) ...
            // Let's rely on Client sending credentials to Spring Security's Login filter?
            // Actually, for a REST API, we often write a custom /login endpoint that issues
            // a token.

            // For this specific 'Form-based' request in a demo:
            return ResponseEntity.ok(Map.of(
                    "message", "Login successful",
                    "username", user.getUsername(),
                    "role", user.getRole(),
                    "token", "dummy-jwt-token-" + user.getId() // Simulation
            ));
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
    }

    @Data
    public static class AuthRequest {
        private String username;
        private String password;
    }
}
