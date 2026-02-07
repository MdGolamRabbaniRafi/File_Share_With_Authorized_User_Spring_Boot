package com.example.filesharing.dto;

import lombok.Data;

import java.util.List;

@Data
public class ShareFileRequest {
    private List<String> emails; // list of emails to share the file with
}
