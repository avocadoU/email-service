package com.crm.email.dto;

public class EmailSettingsDTO {

    private String host;
    private Integer port;
    private String username;
    private String from;
    private boolean receiveEnabled;
    private String receiveFolder;
    private long receiveInterval;
    private String uploadDir;
    private String defaultWorkspaceId;

    public EmailSettingsDTO() {
    }

    public EmailSettingsDTO(
            String host,
            Integer port,
            String username,
            String from,
            boolean receiveEnabled,
            String receiveFolder,
            long receiveInterval,
            String uploadDir,
            String defaultWorkspaceId
    ) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.from = from;
        this.receiveEnabled = receiveEnabled;
        this.receiveFolder = receiveFolder;
        this.receiveInterval = receiveInterval;
        this.uploadDir = uploadDir;
        this.defaultWorkspaceId = defaultWorkspaceId;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public Integer getPort() {
        return port;
    }

    public void setPort(Integer port) {
        this.port = port;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public boolean isReceiveEnabled() {
        return receiveEnabled;
    }

    public void setReceiveEnabled(boolean receiveEnabled) {
        this.receiveEnabled = receiveEnabled;
    }

    public String getReceiveFolder() {
        return receiveFolder;
    }

    public void setReceiveFolder(String receiveFolder) {
        this.receiveFolder = receiveFolder;
    }

    public long getReceiveInterval() {
        return receiveInterval;
    }

    public void setReceiveInterval(long receiveInterval) {
        this.receiveInterval = receiveInterval;
    }

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }

    public String getDefaultWorkspaceId() {
        return defaultWorkspaceId;
    }

    public void setDefaultWorkspaceId(String defaultWorkspaceId) {
        this.defaultWorkspaceId = defaultWorkspaceId;
    }
}
