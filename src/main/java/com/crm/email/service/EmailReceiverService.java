package com.crm.email.service;

import com.crm.email.config.CrmWebhookProperties;
import com.crm.email.config.EmailProperties;
import com.crm.email.model.Email;
import com.crm.email.model.EmailAttachment;
import com.crm.email.model.EmailThread;
import com.crm.email.model.enums.EmailStatus;
import com.crm.email.repository.EmailRepository;
import com.crm.email.repository.EmailThreadRepository;
import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.search.AndTerm;
import jakarta.mail.search.ComparisonTerm;
import jakarta.mail.search.FlagTerm;
import jakarta.mail.search.ReceivedDateTerm;
import jakarta.mail.search.SearchTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;

@Service
public class EmailReceiverService {

    private static final Logger logger = LoggerFactory.getLogger(EmailReceiverService.class);

    private final EmailRepository emailRepository;
    private final EmailThreadRepository emailThreadRepository;
    private final RestTemplate restTemplate;
    private final EmailProperties emailProperties;
    private final CrmWebhookProperties crmWebhookProperties;

    @Value("${spring.mail.imap.host:localhost}")
    private String imapHost;

    @Value("${spring.mail.imap.port:1143}")
    private int imapPort;

    @Value("${spring.mail.username:}")
    private String username;

    @Value("${spring.mail.password:}")
    private String password;

    public EmailReceiverService(
            EmailRepository emailRepository,
            EmailThreadRepository emailThreadRepository,
            EmailProperties emailProperties,
            CrmWebhookProperties crmWebhookProperties
    ) {
        this.emailRepository = emailRepository;
        this.emailThreadRepository = emailThreadRepository;
        this.emailProperties = emailProperties;
        this.crmWebhookProperties = crmWebhookProperties;
        this.restTemplate = new RestTemplate();
    }

    @Scheduled(fixedDelayString = "${email.receive.interval:30000}")
    public void receiveEmails() {
        logger.info("Проверка новых входящих писем");

        Properties props = new Properties();
        props.setProperty("mail.store.protocol", "imaps");
        props.setProperty("mail.imaps.host", imapHost);
        props.setProperty("mail.imaps.port", String.valueOf(imapPort));
        props.setProperty("mail.imaps.ssl.enable", "true");
        props.setProperty("mail.imaps.auth", "true");

        Store store = null;
        Folder folder = null;

        try {
            Session session = Session.getInstance(props);

            store = session.getStore("imaps");
            store.connect(imapHost, imapPort, username, password);

            folder = store.getFolder(emailProperties.getReceive().getFolder());
            folder.open(Folder.READ_WRITE);

            LocalDateTime sinceTime = LocalDateTime.now().minusMinutes(10);

            Date sinceDate = Date.from(
                    sinceTime.atZone(ZoneId.systemDefault()).toInstant()
            );

            SearchTerm recentUnseenMessages = new AndTerm(
                    new FlagTerm(new Flags(Flags.Flag.SEEN), false),
                    new ReceivedDateTerm(ComparisonTerm.GE, sinceDate)
            );

            Message[] messages = folder.search(recentUnseenMessages);

            if (messages.length == 0) {
                logger.debug("Новых писем нет");
                return;
            }

            logger.info("Найдено {} новых писем", messages.length);

            for (Message message : messages) {
                Email savedEmail = saveIncomingEmail(message);

                if (savedEmail != null) {
                    message.setFlag(Flags.Flag.SEEN, true);
                    notifyCrm(savedEmail);
                }
            }

        } catch (Exception e) {
            logger.error("Ошибка при получении писем: {}", e.getMessage(), e);
        } finally {
            closeFolder(folder);
            closeStore(store);
        }
    }

    private Email saveIncomingEmail(Message message) {
        try {
            String messageId = getMessageId(message);

            if (messageId != null && emailRepository.findByMessageId(messageId).isPresent()) {
                logger.debug("Письмо уже существует: {}", messageId);
                return null;
            }

            Email email = new Email();
            email.setMessageId(messageId != null ? messageId : generateMessageId());
            email.setFromEmail(getFrom(message));
            email.setToEmail(getTo(message));
            email.setSubject(getSubject(message));
            email.setBody(getBody(message));
            email.setStatus(EmailStatus.RECEIVED);
            email.setReceivedAt(LocalDateTime.now());
            email.setCreatedAt(LocalDateTime.now());

            EmailThread thread = resolveThread(message, email);
            email.setThread(thread);

            email.setManagerId(thread.getManagerId());

            if (thread.getManagerName() != null && !thread.getManagerName().isBlank()) {
                email.setManagerName(thread.getManagerName());
            } else {
                email.setManagerName("SYSTEM");
            }

            Email savedEmail = emailRepository.save(email);
            saveIncomingAttachments(message, savedEmail);

            logger.info("Сохранено входящее письмо: id={}, from={}, subject={}, threadId={}, managerId={}",
                    savedEmail.getId(),
                    savedEmail.getFromEmail(),
                    savedEmail.getSubject(),
                    thread.getId(),
                    savedEmail.getManagerId());

            return savedEmail;

        } catch (Exception e) {
            logger.error("Ошибка при сохранении входящего письма: {}", e.getMessage(), e);
            return null;
        }
    }

    private EmailThread resolveThread(Message message, Email email) throws MessagingException {
        String inReplyTo = normalizeMessageId(getHeader(message, "In-Reply-To"));

        if (inReplyTo != null) {
            Optional<Email> originalEmail = emailRepository.findByMessageId(inReplyTo);

            if (originalEmail.isPresent() && originalEmail.get().getThread() != null) {
                return originalEmail.get().getThread();
            }

            Optional<EmailThread> existingThread = emailThreadRepository.findByRootMessageId(inReplyTo);

            if (existingThread.isPresent()) {
                return existingThread.get();
            }
        }

        String references = getHeader(message, "References");

        if (references != null) {
            for (String ref : references.split("\\s+")) {
                String normalizedRef = normalizeMessageId(ref);

                if (normalizedRef == null) {
                    continue;
                }

                Optional<Email> originalEmail = emailRepository.findByMessageId(normalizedRef);

                if (originalEmail.isPresent() && originalEmail.get().getThread() != null) {
                    return originalEmail.get().getThread();
                }

                Optional<EmailThread> existingThread = emailThreadRepository.findByRootMessageId(normalizedRef);

                if (existingThread.isPresent()) {
                    return existingThread.get();
                }
            }
        }

        String externalContactEmail = email.getFromEmail();
        String externalContactId = externalContactEmail;

        return emailThreadRepository
                .findByWorkspaceIdAndExternalContactEmail(
                        emailProperties.getDefaultWorkspaceId(),
                        externalContactEmail
                )
                .orElseGet(() -> {
                    EmailThread thread = new EmailThread(
                            email.getSubject(),
                            emailProperties.getDefaultWorkspaceId(),
                            null,
                            externalContactId,
                            externalContactEmail,
                            externalContactEmail,
                            null,
                            "SYSTEM",
                            email.getMessageId()
                    );

                    return emailThreadRepository.save(thread);
                });
    }

    private String normalizeMessageId(String messageId) {
        if (messageId == null || messageId.isBlank()) {
            return null;
        }

        String normalized = messageId.trim();

        if (normalized.startsWith("<") && normalized.endsWith(">")) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }

        return normalized;
    }

    private void saveIncomingAttachments(Message message, Email email) {
        try {
            Object content = message.getContent();

            if (!(content instanceof Multipart multipart)) {
                return;
            }

            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart part = multipart.getBodyPart(i);

                if (!Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
                    continue;
                }

                String originalFileName = StringUtils.cleanPath(
                        part.getFileName() != null ? part.getFileName() : "attachment"
                );

                Path emailDirectory = Paths.get(
                        emailProperties.getAttachments().getUploadDir(),
                        String.valueOf(email.getId())
                );

                Files.createDirectories(emailDirectory);

                String storedFileName = UUID.randomUUID() + "_" + originalFileName;
                Path filePath = emailDirectory.resolve(storedFileName).normalize();

                if (!filePath.startsWith(emailDirectory.normalize())) {
                    throw new IllegalArgumentException("Invalid attachment path");
                }

                try (InputStream inputStream = part.getInputStream()) {
                    Files.copy(inputStream, filePath);
                }

                EmailAttachment attachment = new EmailAttachment();
                attachment.setOriginalFileName(originalFileName);
                attachment.setStoredFileName(storedFileName);
                attachment.setContentType(part.getContentType());
                attachment.setSizeBytes(part.getSize() > 0 ? (long) part.getSize() : 0L);
                attachment.setStoragePath(filePath.toString());

                email.addAttachment(attachment);
            }

            emailRepository.save(email);

        } catch (Exception e) {
            logger.warn("Не удалось сохранить вложения входящего письма id={}: {}",
                    email.getId(), e.getMessage());
        }
    }

    private void notifyCrm(Email email) {
        if (!crmWebhookProperties.isEnabled()) {
            logger.debug("Webhook отключён, пропускаем уведомление для письма id={}", email.getId());
            return;
        }

        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("eventType", "EMAIL_RECEIVED");
            payload.put("emailId", email.getId());
            payload.put("from", email.getFromEmail());
            payload.put("to", email.getToEmail());
            payload.put("subject", email.getSubject());
            payload.put("receivedAt", email.getReceivedAt().toString());
            payload.put("status", email.getStatus().name());

            if (email.getThread() != null) {
                payload.put("threadId", email.getThread().getId());
                payload.put("workspaceId", email.getThread().getWorkspaceId());
                payload.put("eventId", email.getThread().getEventId());
            }

            payload.put("managerId", email.getManagerId());
            payload.put("managerName", email.getManagerName());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    crmWebhookProperties.getUrl(),
                    request,
                    String.class
            );

            logger.info("Webhook отправлен в CRM: emailId={}, status={}",
                    email.getId(), response.getStatusCode());

        } catch (Exception e) {
            logger.warn("Не удалось отправить webhook в CRM: emailId={}, error={}",
                    email.getId(), e.getMessage());
        }
    }

    private String getMessageId(Message message) throws MessagingException {
        String[] messageIds = message.getHeader("Message-ID");
        return messageIds != null && messageIds.length > 0 ? messageIds[0] : null;
    }

    private String getHeader(Message message, String headerName) throws MessagingException {
        String[] headers = message.getHeader(headerName);
        return headers != null && headers.length > 0 ? headers[0] : null;
    }

    private String getFrom(Message message) throws MessagingException {
        Address[] from = message.getFrom();
        return from != null && from.length > 0 ? from[0].toString() : "unknown";
    }

    private String getTo(Message message) throws MessagingException {
        Address[] to = message.getRecipients(Message.RecipientType.TO);
        return to != null && to.length > 0 ? to[0].toString() : "unknown";
    }

    private String getSubject(Message message) throws MessagingException {
        return message.getSubject() != null ? message.getSubject() : "(Без темы)";
    }

    private String getBody(Message message) {
        try {
            Object content = message.getContent();

            if (content instanceof String text) {
                return text;
            }

            if (content instanceof Multipart multipart) {
                return extractTextFromMultipart(multipart);
            }

            return "Невозможно прочитать содержимое письма";

        } catch (Exception e) {
            logger.warn("Ошибка чтения содержимого письма: {}", e.getMessage());
            return "Ошибка чтения содержимого: " + e.getMessage();
        }
    }

    private String extractTextFromMultipart(Multipart multipart) throws Exception {
        StringBuilder plainText = new StringBuilder();
        StringBuilder htmlText = new StringBuilder();

        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);

            if (Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
                continue;
            }

            if (part.isMimeType("text/plain")) {
                plainText.append(part.getContent());
            } else if (part.isMimeType("text/html")) {
                htmlText.append(part.getContent());
            } else if (part.getContent() instanceof Multipart nestedMultipart) {
                plainText.append(extractTextFromMultipart(nestedMultipart));
            }
        }

        if (!plainText.isEmpty()) {
            return plainText.toString();
        }

        if (!htmlText.isEmpty()) {
            return htmlText.toString();
        }

        return "Текст письма отсутствует";
    }

    private void closeFolder(Folder folder) {
        try {
            if (folder != null && folder.isOpen()) {
                folder.close(false);
            }
        } catch (Exception e) {
            logger.warn("Ошибка при закрытии IMAP folder: {}", e.getMessage());
        }
    }

    private void closeStore(Store store) {
        try {
            if (store != null && store.isConnected()) {
                store.close();
            }
        } catch (Exception e) {
            logger.warn("Ошибка при закрытии IMAP store: {}", e.getMessage());
        }
    }

    private String generateMessageId() {
        return UUID.randomUUID() + "@crm-best.ru";
    }
}