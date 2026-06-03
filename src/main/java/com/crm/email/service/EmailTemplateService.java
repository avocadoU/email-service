package com.crm.email.service;

import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

@Service
public class EmailTemplateService {

    private final TemplateEngine templateEngine;

    public EmailTemplateService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    public String renderTemplate(String templateName, Map<String, Object> variables) {
        if (templateName == null || templateName.isBlank()) {
            throw new IllegalArgumentException("Template name must not be empty");
        }

        if (templateName.contains("..")) {
            throw new IllegalArgumentException("Invalid template name");
        }

        Context context = new Context();

        if (variables != null) {
            variables.forEach(context::setVariable);
        }

        try {
            return templateEngine.process("email/" + templateName, context);
        } catch (Exception e) {
            throw new RuntimeException("Failed to render template: " + templateName, e);
        }
    }
}