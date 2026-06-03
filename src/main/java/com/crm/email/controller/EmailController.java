package com.crm.email.controller;

import com.crm.email.access.AccessContext;
import com.crm.email.dto.SendEmailRequest;
import com.crm.email.model.Email;
import com.crm.email.model.enums.EmailStatus;
import com.crm.email.service.EmailService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private static final Logger logger = LoggerFactory.getLogger(EmailController.class);

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<Email> createEmail(
            @Valid @RequestBody SendEmailRequest request,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "POST /api/emails - создание письма: to={}, managerId={}, scheduledAt={}, workspaceId={}, role={}, eventId={}",
                request.getToEmail(),
                request.getManagerId(),
                request.getScheduledAt(),
                workspaceId,
                role,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        Email email = emailService.createEmail(request, context);

        if (email.getStatus() == EmailStatus.SENT) {
            return ResponseEntity.ok(email);
        }

        if (email.getStatus() == EmailStatus.PENDING) {
            return ResponseEntity.status(HttpStatus.CREATED).body(email);
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(email);
    }

    @PostMapping("/send")
    public ResponseEntity<Email> sendEmail(
            @Valid @RequestBody SendEmailRequest request,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "POST /api/emails/send - отправка письма: to={}, managerId={}, workspaceId={}, role={}, eventId={}",
                request.getToEmail(),
                request.getManagerId(),
                workspaceId,
                role,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        Email email = emailService.sendEmail(request, context);

        if (email.getStatus() == EmailStatus.SENT) {
            return ResponseEntity.ok(email);
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(email);
    }

    @PostMapping("/schedule")
    public ResponseEntity<Email> scheduleEmail(
            @Valid @RequestBody SendEmailRequest request,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "POST /api/emails/schedule - планирование письма: to={}, managerId={}, scheduledAt={}, workspaceId={}, role={}, eventId={}",
                request.getToEmail(),
                request.getManagerId(),
                request.getScheduledAt(),
                workspaceId,
                role,
                eventId
        );

        if (request.getScheduledAt() == null) {
            return ResponseEntity.badRequest().build();
        }

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        Email email = emailService.scheduleEmail(
                request,
                request.getScheduledAt(),
                context
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(email);
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<Email> retryEmail(
            @PathVariable Long id,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "POST /api/emails/{}/retry - повторная отправка письма: workspaceId={}, role={}, managerId={}, eventId={}",
                id,
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        Optional<Email> retriedEmail = emailService.retryFailedEmail(id, context);

        if (retriedEmail.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Email email = retriedEmail.get();

        if (email.getStatus() == EmailStatus.SENT) {
            return ResponseEntity.ok(email);
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(email);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Email> getEmailById(
            @PathVariable Long id,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/emails/{} - получение письма: workspaceId={}, role={}, managerId={}, eventId={}",
                id,
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return emailService.getEmailById(id, context)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/message/{messageId}")
    public ResponseEntity<Email> getEmailByMessageId(
            @PathVariable String messageId,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/emails/message/{} - получение письма по messageId: workspaceId={}, role={}, managerId={}, eventId={}",
                messageId,
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return emailService.getEmailByMessageId(messageId, context)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<Page<Email>> getEmails(
            @RequestParam(required = false) EmailStatus status,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        logger.info(
                "GET /api/emails - получение писем: status={}, page={}, size={}, workspaceId={}, role={}, managerId={}, eventId={}",
                status,
                page,
                size,
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));

        Page<Email> emails;

        if (status != null) {
            emails = emailService.getEmailsByStatus(status, pageable, context);
        } else {
            emails = emailService.getAllEmails(pageable, context);
        }

        return ResponseEntity.ok(emails);
    }

    @GetMapping("/manager/{targetManagerId}")
    public ResponseEntity<Page<Email>> getEmailsByManager(
            @PathVariable String targetManagerId,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        logger.info(
                "GET /api/emails/manager/{} - получение писем менеджера: workspaceId={}, role={}, currentManagerId={}, eventId={}",
                targetManagerId,
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<Email> emails = emailService.getEmailsByManager(
                targetManagerId,
                pageable,
                context
        );

        return ResponseEntity.ok(emails);
    }
}