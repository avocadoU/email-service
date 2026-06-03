package com.crm.email.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EmailScheduler {

    private static final Logger logger = LoggerFactory.getLogger(EmailScheduler.class);

    private final EmailService emailService;

    public EmailScheduler(EmailService emailService) {
        this.emailService = emailService;
    }

    @Scheduled(fixedDelayString = "${email.scheduler.delay:60000}")
    public void processPendingEmails() {
        logger.info("Запуск планировщика обработки отложенных писем");

        try {
            emailService.processPendingEmails();
        } catch (Exception e) {
            logger.error("Ошибка в планировщике email", e);
        }
    }
}