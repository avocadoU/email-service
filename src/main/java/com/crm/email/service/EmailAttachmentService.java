package com.crm.email.service;

import com.crm.email.model.EmailAttachment;
import com.crm.email.repository.EmailAttachmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class EmailAttachmentService {

    private final EmailAttachmentRepository emailAttachmentRepository;
    private final FileStorageService fileStorageService;

    public EmailAttachmentService(
            EmailAttachmentRepository emailAttachmentRepository,
            FileStorageService fileStorageService
    ) {
        this.emailAttachmentRepository = emailAttachmentRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public Optional<EmailAttachment> getAttachment(Long emailId, Long attachmentId) {
        return emailAttachmentRepository.findById(attachmentId)
                .filter(attachment -> attachment.getEmail().getId().equals(emailId));
    }

    public byte[] readAttachment(String storagePath) {
        return fileStorageService.readAttachment(storagePath);
    }
}