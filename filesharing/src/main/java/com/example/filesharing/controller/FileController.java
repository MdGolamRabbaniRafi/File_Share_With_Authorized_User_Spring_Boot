package com.example.filesharing.controller;

import com.example.filesharing.dto.ShareFileRequest;
import com.example.filesharing.entity.FileRecord;
import com.example.filesharing.entity.User;
import com.example.filesharing.service.FileService;
import com.example.filesharing.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;
    private final UserService userService; // To fetch users by email for sharing

    // Upload file (only authenticated)
    @PostMapping("/upload")
    public ResponseEntity<?> upload(Authentication auth,
                                    @RequestParam MultipartFile file) throws IOException {
        String uploaderEmail = auth.getName();
        FileRecord record = fileService.uploadFile(file, uploaderEmail);
        return ResponseEntity.ok(record);
    }

    // Share file with selected users
    @PostMapping("/share/{fileId}")
    public ResponseEntity<?> shareFile(@PathVariable Long fileId,
                                       @RequestBody ShareFileRequest request,
                                       Authentication auth) {

        String ownerEmail = auth.getName();
        fileService.shareFileWithUsers(fileId, ownerEmail, request.getEmails());
        return ResponseEntity.ok("File shared successfully");
    }

    // Download file (only if user has access)
    @GetMapping("/download/{fileId}")
    public ResponseEntity<Resource> download(@PathVariable Long fileId,
                                             Authentication auth) throws IOException {

        String userEmail = auth.getName();
        FileRecord record = fileService.getFileIfAccessible(fileId, userEmail);
        Resource resource = fileService.downloadFile(fileId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + record.getOriginalFileName() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }
}
