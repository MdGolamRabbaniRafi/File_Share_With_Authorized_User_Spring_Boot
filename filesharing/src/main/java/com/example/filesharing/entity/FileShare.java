package com.example.filesharing.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
public class FileShare {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private FileRecord file;

    @ManyToOne
    private User sharedWith;
}
