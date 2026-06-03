package com.crm.email.repository;

import com.crm.email.model.EmailThread;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmailThreadRepository extends JpaRepository<EmailThread, Long> {

    Optional<EmailThread> findByRootMessageId(String rootMessageId);

    List<EmailThread> findByExternalContactId(String externalContactId);

    Page<EmailThread> findByExternalContactId(String externalContactId, Pageable pageable);

    List<EmailThread> findByManagerId(String managerId);

    Page<EmailThread> findByManagerId(String managerId, Pageable pageable);

    Optional<EmailThread> findByWorkspaceIdAndExternalContactEmail(
            String workspaceId,
            String externalContactEmail
    );

    List<EmailThread> findByWorkspaceId(String workspaceId);

    List<EmailThread> findByWorkspaceIdAndEventId(
            String workspaceId,
            String eventId
    );

    List<EmailThread> findByWorkspaceIdAndManagerId(
            String workspaceId,
            String managerId
    );

    Optional<EmailThread> findByWorkspaceIdAndEventIdAndExternalContactEmail(
            String workspaceId,
            String eventId,
            String externalContactEmail
    );
}