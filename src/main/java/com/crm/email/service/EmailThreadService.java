package com.crm.email.service;

import com.crm.email.access.AccessContext;
import com.crm.email.access.EmailAccessService;
import com.crm.email.model.Email;
import com.crm.email.model.EmailThread;
import com.crm.email.repository.EmailRepository;
import com.crm.email.repository.EmailThreadRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EmailThreadService {

    private final EmailThreadRepository emailThreadRepository;
    private final EmailRepository emailRepository;
    private final EmailAccessService emailAccessService;

    public EmailThreadService(
            EmailThreadRepository emailThreadRepository,
            EmailRepository emailRepository,
            EmailAccessService emailAccessService
    ) {
        this.emailThreadRepository = emailThreadRepository;
        this.emailRepository = emailRepository;
        this.emailAccessService = emailAccessService;
    }

    @Transactional(readOnly = true)
    public List<EmailThread> getThreads(AccessContext context) {
        return switch (context.getRole()) {
            case ADMIN ->
                    emailThreadRepository.findByWorkspaceId(
                            context.getWorkspaceId()
                    );

            case EVENT_RESPONSIBLE -> {
                if (context.getEventId() == null || context.getEventId().isBlank()) {
                    throw new IllegalArgumentException("eventId is required for EVENT_RESPONSIBLE");
                }

                yield emailThreadRepository.findByWorkspaceIdAndEventId(
                        context.getWorkspaceId(),
                        context.getEventId()
                );
            }

            case MANAGER ->
                    emailThreadRepository.findByWorkspaceIdAndManagerId(
                            context.getWorkspaceId(),
                            context.getManagerId()
                    );
        };
    }

    @Transactional(readOnly = true)
    public EmailThread getThreadById(Long threadId, AccessContext context) {
        EmailThread thread = emailThreadRepository.findById(threadId)
                .orElseThrow(() -> new EntityNotFoundException("EmailThread not found"));

        emailAccessService.checkThreadAccess(thread, context);

        return thread;
    }

    @Transactional(readOnly = true)
    public List<Email> getEmailsByThread(Long threadId, AccessContext context) {
        EmailThread thread = emailThreadRepository.findById(threadId)
                .orElseThrow(() -> new EntityNotFoundException("EmailThread not found"));

        emailAccessService.checkThreadAccess(thread, context);

        return emailRepository.findByThreadId(threadId);
    }
}