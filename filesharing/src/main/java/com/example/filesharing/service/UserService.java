package com.example.filesharing.service;

import com.example.filesharing.entity.User;
import com.example.filesharing.exception.ApiException;
import com.example.filesharing.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    // Fetch verified user by email
    public User getVerifiedUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .filter(User::isVerified)
                .orElseThrow(() -> new ApiException("User not found or not verified: " + email));
    }

    // Fetch user by ID (optional)
    public User getUserById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException("User not found: " + id));
    }
}
