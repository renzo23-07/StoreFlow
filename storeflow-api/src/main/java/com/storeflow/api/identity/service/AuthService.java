package com.storeflow.api.identity.service;

import com.storeflow.api.identity.dto.AuthResponse;
import com.storeflow.api.identity.dto.LoginRequest;
import com.storeflow.api.identity.dto.RegisterRequest;
import com.storeflow.api.identity.entity.User;
import com.storeflow.api.identity.repository.UserRepository;
import com.storeflow.api.security.JwtTokenService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService
    )
    {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request)
    {
        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if(userRepository.existsByEmail(email))
        {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "el correo ya esta registrado");
        }

        String hashedPassword = passwordEncoder.encode(request.password());

        User user = new  User(request.fullName().strip(), email, hashedPassword);

        User savedUser = userRepository.save(user);

        return jwtTokenService.generateToken(savedUser);
    }

    @Transactional (readOnly = true)
    public AuthResponse login(LoginRequest request)
    {
        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email)
                .orElseThrow(this::invalidCredentials);

        if(!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash()))
        {
            throw invalidCredentials();
        }

        return jwtTokenService.generateToken(user);

    }

    private ResponseStatusException invalidCredentials()
    {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Credenciales incorrectas"
        );
    }
}
