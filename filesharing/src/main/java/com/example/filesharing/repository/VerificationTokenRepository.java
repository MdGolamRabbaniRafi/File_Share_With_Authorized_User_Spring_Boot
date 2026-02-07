package com.example.filesharing.repository;


import com.example.filesharing.entity.User;
import com.example.filesharing.entity.VerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, UUID> {
    // Find a verification token by its token string
    Optional<VerificationToken> findByToken(String token);

    // Delete all tokens for a user
    void deleteAllByUser(User user);
}
