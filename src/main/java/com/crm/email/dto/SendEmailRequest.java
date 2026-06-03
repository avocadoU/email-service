package com.crm.email.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class SendEmailRequest {

    @NotBlank(message = "Email получателя обязателен")
    @Email(message = "Некорректный формат email")
    private String toEmail;

    @NotBlank(message = "Тема письма обязательна")
    @Size(max = 255)
    private String subject;

    @NotBlank(message = "Тело письма обязательно")
    @Size(max = 10000)
    private String body;

    @NotBlank(message = "Workspace ID обязателен")
    private String workspaceId;

    private String eventId;

    @NotNull(message = "ID менеджера обязателен")
    private String managerId;

    @NotBlank(message = "Имя менеджера обязательно")
    @Size(max = 100)
    private String managerName;

    private String externalContactId;

    @Size(max = 255)
    private String externalContactEmail;

    @Size(max = 255)
    private String externalContactName;

    private LocalDateTime scheduledAt;

    public SendEmailRequest() {
    }

    public SendEmailRequest(
            String toEmail,
            String subject,
            String body,
            String workspaceId,
            String eventId,
            String managerId,
            String managerName,
            String externalContactId,
            String externalContactEmail,
            String externalContactName
    ) {
        this.toEmail = toEmail;
        this.subject = subject;
        this.body = body;
        this.workspaceId = workspaceId;
        this.eventId = eventId;
        this.managerId = managerId;
        this.managerName = managerName;
        this.externalContactId = externalContactId;
        this.externalContactEmail = externalContactEmail;
        this.externalContactName = externalContactName;
    }

    public String getToEmail() {
        return toEmail;
    }

    public void setToEmail(String toEmail) {
        this.toEmail = toEmail;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(String workspaceId) {
        this.workspaceId = workspaceId;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getManagerId() {
        return managerId;
    }

    public void setManagerId(String managerId) {
        this.managerId = managerId;
    }

    public String getManagerName() {
        return managerName;
    }

    public void setManagerName(String managerName) {
        this.managerName = managerName;
    }

    public String getExternalContactId() {
        return externalContactId;
    }

    public void setExternalContactId(String externalContactId) {
        this.externalContactId = externalContactId;
    }

    public String getExternalContactEmail() {
        return externalContactEmail;
    }

    public void setExternalContactEmail(String externalContactEmail) {
        this.externalContactEmail = externalContactEmail;
    }

    public String getExternalContactName() {
        return externalContactName;
    }

    public void setExternalContactName(String externalContactName) {
        this.externalContactName = externalContactName;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }
}