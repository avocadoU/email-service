package com.crm.email.access;

public enum UserRole {
    ADMIN,
    EVENT_RESPONSIBLE,
    MANAGER;

    public static UserRole from(String role) {
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role is required");
        }

        try {
            return UserRole.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new SecurityException("Unknown role: " + role);
        }
    }
}