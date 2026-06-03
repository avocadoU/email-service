package com.crm.email.dto;

import java.time.LocalDateTime;

public class SystemStatisticsDTO {

    private long totalEmails;
    private long sentEmails;
    private long failedEmails;
    private long pendingEmails;
    private double successRate;
    private LocalDateTime generatedAt;

    public SystemStatisticsDTO() {}

    public SystemStatisticsDTO(long totalEmails,
                               long sentEmails,
                               long failedEmails,
                               long pendingEmails) {
        this.totalEmails = totalEmails;
        this.sentEmails = sentEmails;
        this.failedEmails = failedEmails;
        this.pendingEmails = pendingEmails;
        this.generatedAt = LocalDateTime.now();

        long processedEmails = sentEmails + failedEmails;

        this.successRate = processedEmails > 0
                ? Math.round((double) sentEmails / processedEmails * 10000.0) / 100.0
                : 0.0;
    }

    public long getTotalEmails() { return totalEmails; }
    public void setTotalEmails(long totalEmails) { this.totalEmails = totalEmails; }

    public long getSentEmails() { return sentEmails; }
    public void setSentEmails(long sentEmails) { this.sentEmails = sentEmails; }

    public long getFailedEmails() { return failedEmails; }
    public void setFailedEmails(long failedEmails) { this.failedEmails = failedEmails; }

    public long getPendingEmails() { return pendingEmails; }
    public void setPendingEmails(long pendingEmails) { this.pendingEmails = pendingEmails; }

    public double getSuccessRate() { return successRate; }
    public void setSuccessRate(double successRate) { this.successRate = successRate; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}
