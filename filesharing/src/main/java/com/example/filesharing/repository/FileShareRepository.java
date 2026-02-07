package com.example.filesharing.repository;

import com.example.filesharing.entity.FileRecord;
import com.example.filesharing.entity.FileShare;
import com.example.filesharing.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FileShareRepository extends JpaRepository<FileShare, Long> {

    // Check if a file is already shared with a specific user
    boolean existsByFileAndSharedWith(FileRecord file, User user);

    // Get all users a file is shared with
    List<FileShare> findAllByFile(FileRecord file);

    // Get all files shared with a specific user
    List<FileShare> findAllBySharedWith(User user);
}
