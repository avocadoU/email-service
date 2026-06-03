package com.crm.email.service;

import com.crm.email.access.AccessContext;
import com.crm.email.access.EmailAccessService;
import com.crm.email.dto.SendEmailRequest;
import com.crm.email.dto.SendTemplateEmailRequest;
import com.crm.email.model.Email;
import com.crm.email.model.EmailAttachment;
import com.crm.email.model.EmailThread;
import com.crm.email.model.enums.EmailStatus;
import com.crm.email.config.EmailProperties;
import com.crm.email.repository.EmailRepository;
import com.crm.email.repository.EmailThreadRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@Transactional
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final EmailRepository emailRepository;
    private final EmailThreadRepository emailThreadRepository;
    private final JavaMailSender mailSender;
    private final FileStorageService fileStorageService;
    private final EmailTemplateService emailTemplateService;
    private final EmailProperties emailProperties;
    private final EmailAccessService emailAccessService;

    public EmailService(
            EmailRepository emailRepository,
            EmailThreadRepository emailThreadRepository,
            JavaMailSender mailSender,
            FileStorageService fileStorageService,
            EmailTemplateService emailTemplateService,
            EmailProperties emailProperties,
            EmailAccessService emailAccessService
    ) {
        this.emailRepository = emailRepository;
        this.emailThreadRepository = emailThreadRepository;
        this.mailSender = mailSender;
        this.fileStorageService = fileStorageService;
        this.emailTemplateService = emailTemplateService;
        this.emailProperties = emailProperties;
        this.emailAccessService = emailAccessService;
    }

    public Email createEmail(SendEmailRequest request) {
        if (request.getScheduledAt() != null) {
            return scheduleEmail(request, request.getScheduledAt());
        }

        return sendEmail(request);
    }

    public Email createEmail(SendEmailRequest request, AccessContext context) {
        checkCanCreateEmail(request, context);

        if (request.getScheduledAt() != null) {
            return scheduleEmailInternal(request, request.getScheduledAt());
        }

        return sendEmailInternal(request, null);
    }

    public Email sendEmail(SendEmailRequest request) {
        return sendEmailInternal(request, null);
    }

    public Email sendEmail(SendEmailRequest request, AccessContext context) {
        checkCanCreateEmail(request, context);
        return sendEmailInternal(request, null);
    }

    public Email sendEmail(SendEmailRequest request, MultipartFile[] files) {
        return sendEmailInternal(request, files);
    }

    public Email sendEmail(SendEmailRequest request, MultipartFile[] files, AccessContext context) {
        checkCanCreateEmail(request, context);
        return sendEmailInternal(request, files);
    }

    private Email sendEmailInternal(SendEmailRequest request, MultipartFile[] files) {
        logger.info("Начало отправки письма: to={}, managerId={}",
                request.getToEmail(), request.getManagerId());

        Email email = createEmailRecord(request);
        attachFiles(email, files);

        try {
            sendExistingEmail(email);
        } catch (RuntimeException e) {
            logger.warn("Письмо не было отправлено: id={}, status={}",
                    email.getId(), email.getStatus());
        }

        return emailRepository.save(email);
    }

    public Email scheduleEmail(SendEmailRequest request, LocalDateTime scheduledAt) {
        return scheduleEmailInternal(request, scheduledAt);
    }

    public Email scheduleEmail(
            SendEmailRequest request,
            LocalDateTime scheduledAt,
            AccessContext context
    ) {
        checkCanCreateEmail(request, context);
        return scheduleEmailInternal(request, scheduledAt);
    }

    private Email scheduleEmailInternal(SendEmailRequest request, LocalDateTime scheduledAt) {
        logger.info("Планирование письма: to={}, scheduledAt={}",
                request.getToEmail(), scheduledAt);

        Email email = createEmailRecord(request);
        email.setStatus(EmailStatus.PENDING);
        email.setScheduledAt(scheduledAt);

        Email savedEmail = emailRepository.save(email);

        logger.info("Письмо запланировано: id={}, scheduledAt={}",
                savedEmail.getId(), scheduledAt);

        return savedEmail;
    }

    private void checkCanCreateEmail(SendEmailRequest request, AccessContext context) {
        if (context == null) {
            return;
        }

        String workspaceId = StringUtils.hasText(request.getWorkspaceId())
                ? request.getWorkspaceId()
                : emailProperties.getDefaultWorkspaceId();

        emailAccessService.checkCanSendEmail(
                workspaceId,
                request.getEventId(),
                request.getManagerId(),
                context
        );
    }

    public void processPendingEmails() {
        LocalDateTime now = LocalDateTime.now();

        List<Email> pendingEmails = emailRepository.findPendingEmailsToSend(
                EmailStatus.PENDING,
                now
        );

        if (pendingEmails.isEmpty()) {
            logger.debug("Нет писем для отложенной отправки");
            return;
        }

        logger.info("Найдено {} писем для отложенной отправки", pendingEmails.size());

        for (Email email : pendingEmails) {
            try {
                sendExistingEmail(email);
            } catch (RuntimeException e) {
                logger.warn("Не удалось отправить отложенное письмо: id={}, status={}",
                        email.getId(), email.getStatus());
            }

            emailRepository.save(email);
        }
    }

    private Email createEmailRecord(SendEmailRequest request) {
        Email email = new Email();

        String messageId = generateMessageId();
        String bodyWithSignature = buildBodyWithSignature(request.getBody(), request.getManagerName());

        email.setMessageId(messageId);
        email.setFromEmail(StringUtils.hasText(emailProperties.getFrom())
                ? emailProperties.getFrom()
                : "noreply@crm.com");
        email.setToEmail(request.getToEmail());
        email.setSubject(request.getSubject());
        email.setBody(bodyWithSignature);
        email.setManagerId(request.getManagerId());
        email.setManagerName(request.getManagerName());
        email.setStatus(EmailStatus.PENDING);
        email.setCreatedAt(LocalDateTime.now());

        String externalContactEmail = request.getExternalContactEmail() != null
                ? request.getExternalContactEmail()
                : request.getToEmail();

        String externalContactId = request.getExternalContactId() != null
                ? request.getExternalContactId()
                : externalContactEmail;

        String workspaceId = StringUtils.hasText(request.getWorkspaceId())
                ? request.getWorkspaceId()
                : emailProperties.getDefaultWorkspaceId();

        logger.info(
                "THREAD LOOKUP DEBUG: workspaceId={}, eventId={}, externalContactEmail={}",
                workspaceId,
                request.getEventId(),
                externalContactEmail
        );

        EmailThread thread = emailThreadRepository
                .findByWorkspaceIdAndEventIdAndExternalContactEmail(
                        workspaceId,
                        request.getEventId(),
                        externalContactEmail
                )
                .orElseGet(() -> {
                    EmailThread newThread = new EmailThread(
                            request.getSubject(),
                            workspaceId,
                            request.getEventId(),
                            externalContactId,
                            externalContactEmail,
                            request.getExternalContactName(),
                            request.getManagerId(),
                            request.getManagerName(),
                            messageId
                    );

                    return emailThreadRepository.save(newThread);
                });

        email.setThread(thread);

        return emailRepository.save(email);
    }

    private void sendExistingEmail(Email email) {
        try {
            executeSend(email);
            email.setErrorMessage(null);

            logger.info("Письмо успешно отправлено: id={}, to={}",
                    email.getId(), email.getToEmail());

        } catch (Exception e) {
            email.setStatus(EmailStatus.FAILED);
            email.setErrorMessage(e.getMessage());

            logger.error("Ошибка при отправке письма: id={}, error={}",
                    email.getId(), e.getMessage(), e);

            throw new RuntimeException("Failed to send email", e);
        }
    }

    private void executeSend(Email email) throws MessagingException, MailException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        helper.setFrom(email.getFromEmail());
        helper.setTo(email.getToEmail());
        helper.setSubject(email.getSubject());
        helper.setText(email.getBody(), isBodyHtml(email.getBody()));

        mimeMessage.setHeader("Message-ID", normalizeMessageIdForHeader(email.getMessageId()));
        mimeMessage.setHeader("X-CRM-Email-ID", email.getId().toString());

        if (email.getManagerId() != null) {
            mimeMessage.setHeader("X-CRM-Manager-ID", email.getManagerId().toString());
        }

        if (email.getManagerName() != null) {
            mimeMessage.setHeader("X-CRM-Manager-Name", email.getManagerName());
        }

        if (email.getAttachments() != null) {
            for (EmailAttachment attachment : email.getAttachments()) {
                File file = new File(attachment.getStoragePath());
                helper.addAttachment(attachment.getOriginalFileName(), file);
            }
        }

        mailSender.send(mimeMessage);

        email.setStatus(EmailStatus.SENT);
        email.setSentAt(LocalDateTime.now());
    }

    private void attachFiles(Email email, MultipartFile[] files) {
        if (files == null) {
            return;
        }

        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }

            String storagePath = fileStorageService.saveAttachment(email.getId(), file);

            EmailAttachment attachment = new EmailAttachment();
            attachment.setOriginalFileName(file.getOriginalFilename());
            attachment.setStoredFileName(new File(storagePath).getName());
            attachment.setContentType(file.getContentType());
            attachment.setSizeBytes(file.getSize());
            attachment.setStoragePath(storagePath);

            email.addAttachment(attachment);
        }

        emailRepository.save(email);
    }

    public Optional<Email> retryFailedEmail(Long id) {
        return retryFailedEmailInternal(id);
    }

    public Optional<Email> retryFailedEmail(Long id, AccessContext context) {
        Email email = emailRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Email not found"));

        emailAccessService.checkEmailAccess(email, context);

        return retryFailedEmailInternal(id);
    }

    private Optional<Email> retryFailedEmailInternal(Long id) {
        Optional<Email> emailOpt = emailRepository.findById(id);

        if (emailOpt.isEmpty()) {
            logger.warn("Письмо не найдено для повторной отправки: id={}", id);
            return Optional.empty();
        }

        Email email = emailOpt.get();

        if (email.getStatus() != EmailStatus.FAILED) {
            logger.warn("Повторная отправка возможна только для FAILED писем: id={}, status={}",
                    id, email.getStatus());
            return Optional.empty();
        }

        try {
            sendExistingEmail(email);
        } catch (RuntimeException e) {
            logger.warn("Повторная отправка не удалась: id={}, status={}",
                    email.getId(), email.getStatus());
        }

        return Optional.of(emailRepository.save(email));
    }

    public Email sendTemplateEmail(SendTemplateEmailRequest request) {
        String htmlBody = emailTemplateService.renderTemplate(
                request.getTemplateName(),
                request.getVariables()
        );

        SendEmailRequest emailRequest = buildEmailRequestFromTemplate(request, htmlBody);

        return sendEmail(emailRequest);
    }

    public Email sendTemplateEmail(SendTemplateEmailRequest request, AccessContext context) {
        String htmlBody = emailTemplateService.renderTemplate(
                request.getTemplateName(),
                request.getVariables()
        );

        SendEmailRequest emailRequest = buildEmailRequestFromTemplate(request, htmlBody);

        return sendEmail(emailRequest, context);
    }

    public Email scheduleTemplateEmail(SendTemplateEmailRequest request, LocalDateTime scheduledAt) {
        String htmlBody = emailTemplateService.renderTemplate(
                request.getTemplateName(),
                request.getVariables()
        );

        SendEmailRequest emailRequest = buildEmailRequestFromTemplate(request, htmlBody);
        emailRequest.setScheduledAt(scheduledAt);

        return createEmail(emailRequest);
    }

    public Email scheduleTemplateEmail(
            SendTemplateEmailRequest request,
            LocalDateTime scheduledAt,
            AccessContext context
    ) {
        String htmlBody = emailTemplateService.renderTemplate(
                request.getTemplateName(),
                request.getVariables()
        );

        SendEmailRequest emailRequest = buildEmailRequestFromTemplate(request, htmlBody);
        emailRequest.setScheduledAt(scheduledAt);

        return createEmail(emailRequest, context);
    }

    private SendEmailRequest buildEmailRequestFromTemplate(
            SendTemplateEmailRequest request,
            String htmlBody
    ) {
        SendEmailRequest emailRequest = new SendEmailRequest();

        emailRequest.setToEmail(request.getToEmail());
        emailRequest.setSubject(request.getSubject());
        emailRequest.setBody(htmlBody);
        emailRequest.setWorkspaceId(emailProperties.getDefaultWorkspaceId());
        emailRequest.setManagerId(request.getManagerId());
        emailRequest.setManagerName(request.getManagerName());

        return emailRequest;
    }

    private String normalizeMessageIdForHeader(String messageId) {
        if (messageId == null || messageId.isBlank()) {
            return "<" + UUID.randomUUID() + "@crm-best.ru>";
        }

        String trimmed = messageId.trim();

        if (trimmed.startsWith("<") && trimmed.endsWith(">")) {
            return trimmed;
        }

        return "<" + trimmed + ">";
    }

    private String buildBodyWithSignature(String body, String managerName) {
        if (body == null) {
            body = "";
        }

        if (containsSignature(body)) {
            return body;
        }

        if (isBodyHtml(body)) {
            return body + "<br/><br/>С уважением,<br/>" + managerName;
        }

        return body + "\n\nС уважением,\n" + managerName;
    }

    private boolean containsSignature(String body) {
        String normalized = body.toLowerCase();
        return Pattern.compile(".*\\b(с\\s*уважением|best\\s*regards|kind\\s*regards|regards)\\b.*", Pattern.DOTALL)
                .matcher(normalized)
                .matches();
    }

    private boolean isBodyHtml(String body) {
        if (!StringUtils.hasText(body)) {
            return false;
        }

        String lowerCase = body.toLowerCase();
        return lowerCase.contains("<html")
                || lowerCase.contains("<body")
                || lowerCase.contains("<div")
                || lowerCase.contains("<br")
                || lowerCase.contains("&nbsp;");
    }

    private String generateMessageId() {
        return UUID.randomUUID() + "@crm-best.ru";
    }

    @Transactional(readOnly = true)
    public Page<Email> getAllEmails(Pageable pageable) {
        return emailRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Email> getAllEmails(Pageable pageable, AccessContext context) {
        return emailRepository.findAll(pageable)
                .map(email -> {
                    emailAccessService.checkEmailAccess(email, context);
                    return email;
                });
    }

    @Transactional(readOnly = true)
    public Optional<Email> getEmailById(Long id) {
        return emailRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Email> getEmailById(Long id, AccessContext context) {
        Optional<Email> emailOpt = emailRepository.findById(id);

        emailOpt.ifPresent(email -> emailAccessService.checkEmailAccess(email, context));

        return emailOpt;
    }

    @Transactional(readOnly = true)
    public Optional<Email> getEmailByMessageId(String messageId) {
        return emailRepository.findByMessageId(messageId);
    }

    @Transactional(readOnly = true)
    public Optional<Email> getEmailByMessageId(String messageId, AccessContext context) {
        Optional<Email> emailOpt = emailRepository.findByMessageId(messageId);

        emailOpt.ifPresent(email -> emailAccessService.checkEmailAccess(email, context));

        return emailOpt;
    }

    @Transactional(readOnly = true)
    public List<Email> getEmailsByStatus(EmailStatus status) {
        return emailRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public Page<Email> getEmailsByStatus(EmailStatus status, Pageable pageable) {
        return emailRepository.findByStatus(status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Email> getEmailsByStatus(
            EmailStatus status,
            Pageable pageable,
            AccessContext context
    ) {
        return emailRepository.findByStatus(status, pageable)
                .map(email -> {
                    emailAccessService.checkEmailAccess(email, context);
                    return email;
                });
    }

    @Transactional(readOnly = true)
    public List<Email> getEmailsByManager(String managerId) {
        return emailRepository.findByManagerId(managerId);
    }

    @Transactional(readOnly = true)
    public Page<Email> getEmailsByManager(String managerId, Pageable pageable) {
        return emailRepository.findByManagerId(managerId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Email> getEmailsByManager(
            String managerId,
            Pageable pageable,
            AccessContext context
    ) {
        return emailRepository.findByManagerId(managerId, pageable)
                .map(email -> {
                    emailAccessService.checkEmailAccess(email, context);
                    return email;
                });
    }

    @Transactional(readOnly = true)
    public List<Email> getEmailsByToEmail(String toEmail) {
        return emailRepository.findByToEmail(toEmail);
    }

    @Transactional(readOnly = true)
    public List<Email> getEmailsByFromEmail(String fromEmail) {
        return emailRepository.findByFromEmail(fromEmail);
    }
}