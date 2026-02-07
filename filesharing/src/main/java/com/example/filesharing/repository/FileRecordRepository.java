package com.example.filesharing.repository;

import com.example.filesharing.entity.FileRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FileRecordRepository extends JpaRepository<FileRecord, Long> {
//    Optional<FileRecord> findByOtp(String otp);
}