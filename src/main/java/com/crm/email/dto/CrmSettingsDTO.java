package com.crm.email.dto;

public class CrmSettingsDTO {

    private String url;
    private boolean enabled;

    public CrmSettingsDTO() {
    }

    public CrmSettingsDTO(String url, boolean enabled) {
        this.url = url;
        this.enabled = enabled;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
