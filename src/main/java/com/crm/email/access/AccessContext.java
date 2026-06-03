package com.crm.email.access;

import com.crm.email.access.UserRole;

public class AccessContext {

    private final String workspaceId;
    private final String eventId;
    private final String managerId;
    private final UserRole role;

    public AccessContext(String workspaceId, String eventId, String managerId, String role) {
        if (workspaceId == null || workspaceId.isBlank()) {
            throw new IllegalArgumentException("workspaceId is required");
        }

        if (managerId == null) {
            throw new IllegalArgumentException("managerId is required");
        }

        this.workspaceId = workspaceId;
        this.eventId = eventId;
        this.managerId = managerId;
        this.role = UserRole.from(role);
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getManagerId() {
        return managerId;
    }

    public UserRole getRole() {
        return role;
    }
}