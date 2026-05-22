package com.example.bank_backend.service;

import com.example.bank_backend.entity.User;
import com.example.bank_backend.repository.UserRepository;
import com.example.bank_backend.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, JwtUtil jwtUtil, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
    }

    // Register a new user with role CUSTOMER
    public User register(String email, String rawPassword) {
        Optional<User> exist = userRepository.findByEmail(email);
        if (exist.isPresent()) {
            throw new RuntimeException("Email already registered");
        }
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole("CUSTOMER");
        return userRepository.save(u);
    }

    // Login and return JWT token
    public String login(String email, String rawPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new RuntimeException("Invalid credentials");
        }

        // Subject = user id (string), claim role
        return jwtUtil.generateToken(user.getId().toString(), user.getRole());
    }
}
