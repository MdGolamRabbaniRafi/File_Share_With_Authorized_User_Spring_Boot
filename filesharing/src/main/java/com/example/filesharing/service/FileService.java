package com.example.filesharing.service;

import com.example.filesharing.entity.FileRecord;
import com.example.filesharing.entity.FileShare;
import com.example.filesharing.entity.User;
import com.example.filesharing.exception.ApiException;
import com.example.filesharing.repository.FileRecordRepository;
import com.example.filesharing.repository.FileShareRepository;
import com.example.filesharing.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FileService {

    private static final String STORAGE_PATH = "uploads/";

    private final FileRecordRepository fileRecordRepository;
    private final FileShareRepository fileShareRepository;
    private final UserRepository userRepository;

    // ------------------------
    // Upload file
    // ------------------------
    public FileRecord uploadFile(MultipartFile file, String uploaderEmail) throws IOException {

        if (file.getSize() > 50 * 1024 * 1024) {
            throw new ApiException("File size exceeds 50MB limit");
        }

        Files.createDirectories(Paths.get(STORAGE_PATH));

        String storedName = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path path = Paths.get(STORAGE_PATH + storedName);
        Files.copy(file.getInputStream(), path);

        // Fetch uploader
        User uploader = userRepository.findByEmail(uploaderEmail)
                .orElseThrow(() -> new ApiException("Uploader not found"));

        // Save file record
        FileRecord record = new FileRecord();
        record.setOriginalFileName(file.getOriginalFilename());
        record.setStoredFileName(storedName);
        record.setUploadTime(LocalDateTime.now());
        record.setUploadedBy(uploader);
        record.setShareToken(UUID.randomUUID().toString());

        return fileRecordRepository.save(record);
    }

    // ------------------------
    // Share file with users
    // ------------------------
    public void shareFileWithUsers(Long fileId, String ownerEmail, List<String> emails) {

        FileRecord file = fileRecordRepository.findById(fileId)
                .orElseThrow(() -> new ApiException("File not found"));

        // Only owner can share
        if (!file.getUploadedBy().getEmail().equals(ownerEmail)) {
            throw new ApiException("You are not allowed to share this file");
        }

        // Fetch users to share with
        List<User> users = emails.stream()
                .map(email -> userRepository.findByEmail(email)
                        .orElseThrow(() -> new ApiException("User not found: " + email)))
                .filter(User::isVerified)
                .collect(Collectors.toList());

        if (users.isEmpty()) {
            throw new ApiException("No valid users to share with");
        }

        // Save sharing info
        for (User user : users) {
            boolean alreadyShared = fileShareRepository.existsByFileAndSharedWith(file, user);
            if (!alreadyShared) {
                FileShare share = new FileShare();
                share.setFile(file);
                share.setSharedWith(user);
                fileShareRepository.save(share);
            }
        }
    }

    // ------------------------
    // Get file if user has access
    // ------------------------
    public FileRecord getFileIfAccessible(Long fileId, String userEmail) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ApiException("User not found"));

        FileRecord file = fileRecordRepository.findById(fileId)
                .orElseThrow(() -> new ApiException("File not found"));

        boolean hasAccess = file.getUploadedBy().getEmail().equals(userEmail) ||
                fileShareRepository.existsByFileAndSharedWith(file, user);

        if (!hasAccess) {
            throw new ApiException("You do not have access to this file");
        }

        return file;
    }

    // ------------------------
    // Download file resource
    // ------------------------
    public Resource downloadFile(Long fileId) throws IOException {

        FileRecord record = fileRecordRepository.findById(fileId)
                .orElseThrow(() -> new ApiException("File not found"));

        Path path = Paths.get(STORAGE_PATH + record.getStoredFileName());
        if (!Files.exists(path)) {
            throw new ApiException("File not found on disk");
        }

        return new UrlResource(path.toUri());
    }
}
