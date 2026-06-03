package com.crm.email.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "email_threads")
public class EmailThread {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String subject;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(name = "event_id")
    private String eventId;

    @Column(name = "external_contact_id", nullable = false)
    private String externalContactId;

    @Column(name = "external_contact_email")
    private String externalContactEmail;

    @Column(name = "external_contact_name")
    private String externalContactName;

    @Column(name = "manager_id", nullable = false)
    private String managerId;

    @Column(name = "manager_name")
    private String managerName;

    @Column(name = "root_message_id", unique = true, updatable = false)
    private String rootMessageId;

    @JsonIgnore
    @OneToMany(mappedBy = "thread", cascade = CascadeType.ALL, orphanRemoval = false)
    private List<Email> emails = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public EmailThread() {
    }

    public EmailThread(
            String subject,
            String workspaceId,
            String eventId,
            String externalContactId,
            String externalContactEmail,
            String externalContactName,
            String managerId,
            String managerName,
            String rootMessageId
    ) {
        this.subject = subject;
        this.workspaceId = workspaceId;
        this.eventId = eventId;
        this.externalContactId = externalContactId;
        this.externalContactEmail = externalContactEmail;
        this.externalContactName = externalContactName;
        this.managerId = managerId;
        this.managerName = managerName;
        this.rootMessageId = rootMessageId;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void addEmail(Email email) {
        emails.add(email);
        email.setThread(this);
    }

    public void removeEmail(Email email) {
        emails.remove(email);
        email.setThread(null);
    }

    public Long getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getExternalContactId() {
        return externalContactId;
    }

    public String getExternalContactEmail() {
        return externalContactEmail;
    }

    public String getExternalContactName() {
        return externalContactName;
    }

    public String getManagerId() {
        return managerId;
    }

    public String getManagerName() {
        return managerName;
    }

    public String getRootMessageId() {
        return rootMessageId;
    }

    public List<Email> getEmails() {
        return emails;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public void setWorkspaceId(String workspaceId) {
        this.workspaceId = workspaceId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public void setExternalContactId(String externalContactId) {
        this.externalContactId = externalContactId;
    }

    public void setExternalContactEmail(String externalContactEmail) {
        this.externalContactEmail = externalContactEmail;
    }

    public void setExternalContactName(String externalContactName) {
        this.externalContactName = externalContactName;
    }

    public void setManagerId(String managerId) {
        this.managerId = managerId;
    }

    public void setManagerName(String managerName) {
        this.managerName = managerName;
    }

    public void setRootMessageId(String rootMessageId) {
        this.rootMessageId = rootMessageId;
    }

    public void setEmails(List<Email> emails) {
        this.emails = emails;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}