package com.crm.email.controller;

import com.crm.email.access.AccessContext;
import com.crm.email.model.Email;
import com.crm.email.model.EmailThread;
import com.crm.email.service.EmailThreadService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/threads")
public class EmailThreadController {

    private static final Logger logger = LoggerFactory.getLogger(EmailThreadController.class);

    private final EmailThreadService emailThreadService;

    public EmailThreadController(EmailThreadService emailThreadService) {
        this.emailThreadService = emailThreadService;
    }

    @GetMapping
    public ResponseEntity<List<EmailThread>> getThreads(
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/threads - workspaceId={}, role={}, managerId={}, eventId={}",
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

        List<EmailThread> threads = emailThreadService.getThreads(context);

        return ResponseEntity.ok(threads);
    }

    @GetMapping("/{threadId}")
    public ResponseEntity<EmailThread> getThreadById(
            @PathVariable Long threadId,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/threads/{} - workspaceId={}, role={}, managerId={}, eventId={}",
                threadId,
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

        EmailThread thread = emailThreadService.getThreadById(
                threadId,
                context
        );

        return ResponseEntity.ok(thread);
    }

    @GetMapping("/{threadId}/emails")
    public ResponseEntity<List<Email>> getEmailsByThread(
            @PathVariable Long threadId,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/threads/{}/emails - workspaceId={}, role={}, managerId={}, eventId={}",
                threadId,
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

        List<Email> emails = emailThreadService.getEmailsByThread(
                threadId,
                context
        );

        return ResponseEntity.ok(emails);
    }
}