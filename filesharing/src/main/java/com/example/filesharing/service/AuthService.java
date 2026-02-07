package com.example.filesharing.service;

import com.example.filesharing.config.JwtUtil;
import com.example.filesharing.dto.AuthResponse;
import com.example.filesharing.dto.LoginRequest;
import com.example.filesharing.dto.RegisterRequest;
import com.example.filesharing.entity.User;
import com.example.filesharing.entity.VerificationToken;
import com.example.filesharing.exception.ApiException;
import com.example.filesharing.repository.UserRepository;
import com.example.filesharing.repository.VerificationTokenRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepo;
    private final VerificationTokenRepository tokenRepo;
    private final PasswordEncoder encoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    // ------------------------
    // Register user
    // ------------------------
    @Transactional
    public void register(RegisterRequest request) {
        var existingUser = userRepo.findByEmail(request.getEmail());

        if (existingUser.isPresent()) {
            User user = existingUser.get();

            if (user.isVerified()) {
                throw new ApiException("Email already registered");
            }

            // Resend email only after 5 minutes
            if (user.getLastEmailSentAt() != null &&
                    user.getLastEmailSentAt().isAfter(LocalDateTime.now().minusMinutes(5))) {
                throw new ApiException("Please wait 5 minutes before requesting again");
            }

            sendVerification(user);
            throw new ApiException("Email not verified. Verification email resent.");
        }

        // New user
        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(encoder.encode(request.getPassword()));
        userRepo.save(user);

        sendVerification(user);
    }

    // ------------------------
    // Login user
    // ------------------------
    public AuthResponse login(LoginRequest request) {
        User user = userRepo.findByEmail(request.getEmail())
                .orElseThrow(() -> new ApiException("Invalid credentials"));

        if (!encoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException("Invalid credentials");
        }

        if (!user.isVerified()) {
            throw new ApiException("Email not verified");
        }

        return new AuthResponse(
                user.getEmail(),
                jwtUtil.generateToken(user.getEmail()),
                "Login successful"
        );
    }

    // ------------------------
    // Verify email
    // ------------------------
    public void verify(String token) {
        VerificationToken vt = tokenRepo.findByToken(token)
                .orElseThrow(() -> new ApiException("Invalid token"));

        if (vt.isUsed() || vt.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException("Token expired or already used");
        }

        User user = vt.getUser();
        user.setVerified(true);
        userRepo.save(user);

        vt.setUsed(true);
        tokenRepo.save(vt);
    }

    // ------------------------
    // Send verification email
    // ------------------------
    private void sendVerification(User user) {
        tokenRepo.deleteAllByUser(user);

        VerificationToken token = new VerificationToken();
        token.setToken(UUID.randomUUID().toString());
        token.setUser(user);
        token.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        tokenRepo.save(token);

        user.setLastEmailSentAt(LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault()));
        userRepo.save(user);

        String link = "http://localhost:8081/api/auth/verify?token=" + token.getToken();
        emailService.sendVerificationEmail(user.getEmail(), link);
    }
}
