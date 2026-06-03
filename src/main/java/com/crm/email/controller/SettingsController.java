package com.crm.email.controller;

import com.crm.email.config.CrmWebhookProperties;
import com.crm.email.config.EmailProperties;
import com.crm.email.dto.CrmSettingsDTO;
import com.crm.email.dto.EmailSettingsDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private static final Logger logger = LoggerFactory.getLogger(SettingsController.class);

    private final EmailProperties emailProperties;
    private final CrmWebhookProperties crmWebhookProperties;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.port:0}")
    private int mailPort;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    public SettingsController(
            EmailProperties emailProperties,
            CrmWebhookProperties crmWebhookProperties
    ) {
        this.emailProperties = emailProperties;
        this.crmWebhookProperties = crmWebhookProperties;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getSettings() {
        logger.info("GET /api/settings - запрос текущих настроек приложения");

        Map<String, Object> result = new HashMap<>();
        result.put("email", buildEmailSettings());
        result.put("crm", buildCrmSettings());

        return ResponseEntity.ok(result);
    }

    @GetMapping("/email")
    public ResponseEntity<EmailSettingsDTO> getEmailSettings() {
        logger.info("GET /api/settings/email - запрос настроек почты");
        return ResponseEntity.ok(buildEmailSettings());
    }

    @GetMapping("/crm")
    public ResponseEntity<CrmSettingsDTO> getCrmSettings() {
        logger.info("GET /api/settings/crm - запрос настроек CRM вебхука");
        return ResponseEntity.ok(buildCrmSettings());
    }

    private EmailSettingsDTO buildEmailSettings() {
        return new EmailSettingsDTO(
                mailHost,
                mailPort,
                mailUsername,
                emailProperties.getFrom(),
                emailProperties.getReceive().isEnabled(),
                emailProperties.getReceive().getFolder(),
                emailProperties.getReceive().getInterval(),
                emailProperties.getAttachments().getUploadDir(),
                emailProperties.getDefaultWorkspaceId()
        );
    }

    private CrmSettingsDTO buildCrmSettings() {
        return new CrmSettingsDTO(
                crmWebhookProperties.getUrl(),
                crmWebhookProperties.isEnabled()
        );
    }
}
