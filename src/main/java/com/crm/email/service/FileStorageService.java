package com.crm.email.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileStorageService {

    @Value("${email.attachments.upload-dir:uploads/email-attachments}")
    private String uploadDir;

    public String saveAttachment(Long emailId, MultipartFile file) {
        try {
            Path emailDirectory = Paths.get(uploadDir, String.valueOf(emailId));
            Files.createDirectories(emailDirectory);

            String originalFileName = StringUtils.cleanPath(
                    file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment"
            );

            String storedFileName = UUID.randomUUID() + "_" + originalFileName;
            Path filePath = emailDirectory.resolve(storedFileName).normalize();

            if (!filePath.startsWith(emailDirectory.normalize())) {
                throw new IllegalArgumentException("Invalid file path");
            }

            file.transferTo(filePath.toFile());

            return filePath.toString();

        } catch (IOException e) {
            throw new IllegalStateException("Failed to save attachment", e);
        }
    }

    public byte[] readAttachment(String storagePath) {
        try {
            Path path = Paths.get(storagePath);

            if (!Files.exists(path)) {
                throw new EntityNotFoundException("File not found: " + storagePath);
            }

            return Files.readAllBytes(path);

        } catch (IOException e) {
            throw new IllegalStateException("Failed to read attachment", e);
        }
    }

    public void deleteAttachment(String storagePath) {
        try {
            Path path = Paths.get(storagePath);

            if (!Files.exists(path)) {
                throw new EntityNotFoundException("File not found: " + storagePath);
            }

            Files.delete(path);

        } catch (IOException e) {
            throw new IllegalStateException("Failed to delete attachment", e);
        }
    }
}