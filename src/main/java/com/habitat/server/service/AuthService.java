package com.habitat.server.service;

import com.habitat.server.dto.AuthResponse;
import com.habitat.server.dto.LoginRequest;
import com.habitat.server.dto.RegisterRequest;
import com.habitat.server.exception.EmailAlreadyRegisteredException;
import com.habitat.server.exception.InvalidCredentialsException;
import com.habitat.server.model.User;
import com.habitat.server.repository.UserRepository;
import com.habitat.server.security.JwtService;
import com.habitat.server.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                        AuthenticationManager authenticationManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        User saved = userRepository.save(user);

        String token = jwtService.generateToken(saved.getId(), saved.getEmail());
        return new AuthResponse(token, saved.getEmail());
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());
        try {
            var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password()));
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            String token = jwtService.generateToken(principal.getId(), principal.getUsername());
            return new AuthResponse(token, principal.getUsername());
        } catch (AuthenticationException e) {
            throw new InvalidCredentialsException();
        }
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
