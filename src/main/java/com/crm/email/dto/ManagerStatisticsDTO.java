package com.crm.email.dto;

public class ManagerStatisticsDTO {

    private String managerId;
    private String managerName;
    private long totalEmails;
    private long sentEmails;
    private long pendingEmails;

    public ManagerStatisticsDTO() {
    }

    public ManagerStatisticsDTO(String managerId,
                                String managerName,
                                long totalEmails,
                                long sentEmails,
                                long pendingEmails) {
        this.managerId = managerId;
        this.managerName = managerName;
        this.totalEmails = totalEmails;
        this.sentEmails = sentEmails;
        this.pendingEmails = pendingEmails;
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

    public long getTotalEmails() {
        return totalEmails;
    }

    public void setTotalEmails(long totalEmails) {
        this.totalEmails = totalEmails;
    }

    public long getSentEmails() {
        return sentEmails;
    }

    public void setSentEmails(long sentEmails) {
        this.sentEmails = sentEmails;
    }

    public long getPendingEmails() {
        return pendingEmails;
    }

    public void setPendingEmails(long pendingEmails) {
        this.pendingEmails = pendingEmails;
    }
}