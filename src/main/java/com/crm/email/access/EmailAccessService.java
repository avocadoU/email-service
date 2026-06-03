package com.crm.email.access;

import com.crm.email.model.Email;
import com.crm.email.model.EmailThread;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class EmailAccessService {

    public boolean canAccessThread(EmailThread thread, AccessContext context) {
        if (thread == null) {
            return false;
        }

        if (!safeEquals(thread.getWorkspaceId(), context.getWorkspaceId())) {
            return false;
        }

        return switch (context.getRole()) {
            case ADMIN -> true;

            case EVENT_RESPONSIBLE ->
                    context.getEventId() != null
                            && !context.getEventId().isBlank()
                            && safeEquals(thread.getEventId(), context.getEventId());

            case MANAGER ->
                    safeEquals(thread.getManagerId(), context.getManagerId());
        };
    }

    public void checkThreadAccess(EmailThread thread, AccessContext context) {
        if (!canAccessThread(thread, context)) {
            throw new AccessDeniedException("Access denied to email thread");
        }
    }

    public boolean canAccessEmail(Email email, AccessContext context) {
        if (email == null || email.getThread() == null) {
            return false;
        }

        return canAccessThread(email.getThread(), context);
    }

    public void checkEmailAccess(Email email, AccessContext context) {
        if (!canAccessEmail(email, context)) {
            throw new AccessDeniedException("Access denied to email");
        }
    }

    public void checkCanSendEmail(
            String workspaceId,
            String eventId,
            String managerId,
            AccessContext context
    ) {
        if (!safeEquals(workspaceId, context.getWorkspaceId())) {
            throw new AccessDeniedException("Access denied: workspace mismatch");
        }

        switch (context.getRole()) {
            case ADMIN -> {
                return;
            }

            case EVENT_RESPONSIBLE -> {
                if (eventId == null || eventId.isBlank()) {
                    throw new AccessDeniedException("eventId is required for EVENT_RESPONSIBLE");
                }

                if (!safeEquals(eventId, context.getEventId())) {
                    throw new AccessDeniedException("Access denied: event mismatch");
                }
            }

            case MANAGER -> {
                if (!safeEquals(managerId, context.getManagerId())) {
                    throw new AccessDeniedException("Access denied: manager mismatch");
                }
            }
        }
    }

    public boolean canAccessWorkspaceStatistics(AccessContext context, String workspaceId) {
        return context.getRole() == UserRole.ADMIN
                && safeEquals(context.getWorkspaceId(), workspaceId);
    }

    public boolean canAccessEventStatistics(
            AccessContext context,
            String workspaceId,
            String eventId
    ) {
        if (!safeEquals(context.getWorkspaceId(), workspaceId)) {
            return false;
        }

        return switch (context.getRole()) {
            case ADMIN -> true;
            case EVENT_RESPONSIBLE -> safeEquals(context.getEventId(), eventId);
            case MANAGER -> false;
        };
    }

    public boolean canAccessManagerStatistics(
            AccessContext context,
            String workspaceId,
            String managerId
    ) {
        if (!safeEquals(context.getWorkspaceId(), workspaceId)) {
            return false;
        }

        return switch (context.getRole()) {
            case ADMIN -> true;
            case EVENT_RESPONSIBLE -> true;
            case MANAGER -> safeEquals(context.getManagerId(), managerId);
        };
    }

    private boolean safeEquals(Object first, Object second) {
        return first != null && first.equals(second);
    }
}