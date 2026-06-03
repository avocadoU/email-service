package com.crm.email.service;

import com.crm.email.access.AccessContext;
import com.crm.email.access.EmailAccessService;
import com.crm.email.access.UserRole;
import com.crm.email.dto.DateRangeStatisticsDTO;
import com.crm.email.dto.ManagerStatisticsDTO;
import com.crm.email.dto.SystemStatisticsDTO;
import com.crm.email.model.Email;
import com.crm.email.model.enums.EmailStatus;
import com.crm.email.repository.EmailRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StatisticsService {

    private static final Logger logger = LoggerFactory.getLogger(StatisticsService.class);

    private final EmailRepository emailRepository;
    private final EmailAccessService emailAccessService;

    public StatisticsService(
            EmailRepository emailRepository,
            EmailAccessService emailAccessService
    ) {
        this.emailRepository = emailRepository;
        this.emailAccessService = emailAccessService;
    }

    public SystemStatisticsDTO getEmailStatistics(AccessContext context) {
        logger.info(
                "Запрос общей статистики по письмам: workspaceId={}, role={}, managerId={}, eventId={}",
                context.getWorkspaceId(),
                context.getRole(),
                context.getManagerId(),
                context.getEventId()
        );

        List<Email> emails = getAccessibleEmails(context);

        long totalEmails = emails.size();
        long sentEmails = countByStatus(emails, EmailStatus.SENT);
        long failedEmails = countByStatus(emails, EmailStatus.FAILED);
        long pendingEmails = countByStatus(emails, EmailStatus.PENDING);

        return new SystemStatisticsDTO(
                totalEmails,
                sentEmails,
                failedEmails,
                pendingEmails
        );
    }

    public List<ManagerStatisticsDTO> getStatisticsByManager(AccessContext context) {
        logger.info(
                "Запрос статистики по менеджерам: workspaceId={}, role={}, managerId={}, eventId={}",
                context.getWorkspaceId(),
                context.getRole(),
                context.getManagerId(),
                context.getEventId()
        );

        List<Email> emails = getAccessibleEmails(context);

        Map<String, List<Email>> emailsByManager = emails.stream()
                .filter(email -> email.getManagerId() != null)
                .collect(Collectors.groupingBy(Email::getManagerId));

        return emailsByManager.entrySet()
                .stream()
                .map(entry -> buildManagerStatistics(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(ManagerStatisticsDTO::getManagerId))
                .toList();
    }

    public ManagerStatisticsDTO getStatisticsByManagerId(
            String targetManagerId,
            AccessContext context
    ) {
        logger.info(
                "Запрос статистики менеджера: targetManagerId={}, workspaceId={}, role={}, currentManagerId={}, eventId={}",
                targetManagerId,
                context.getWorkspaceId(),
                context.getRole(),
                context.getManagerId(),
                context.getEventId()
        );

        checkCanAccessManagerStatistics(targetManagerId, context);

        List<Email> managerEmails = getAccessibleEmails(context)
                .stream()
                .filter(email -> targetManagerId.equals(email.getManagerId()))
                .toList();

        if (managerEmails.isEmpty()) {
            throw new IllegalArgumentException("Менеджер не найден или нет доступных писем: " + targetManagerId);
        }

        return buildManagerStatistics(targetManagerId, managerEmails);
    }

    public DateRangeStatisticsDTO getStatisticsByDateRange(
            LocalDateTime dateFrom,
            LocalDateTime dateTo,
            AccessContext context
    ) {
        logger.info(
                "Запрос статистики за период: {} - {}, workspaceId={}, role={}, managerId={}, eventId={}",
                dateFrom,
                dateTo,
                context.getWorkspaceId(),
                context.getRole(),
                context.getManagerId(),
                context.getEventId()
        );

        validateDateRange(dateFrom, dateTo);

        List<Email> emails = getAccessibleEmails(context)
                .stream()
                .filter(email -> isEmailInDateRange(email, dateFrom, dateTo))
                .toList();

        long totalEmails = emails.size();
        long sentEmails = countByStatus(emails, EmailStatus.SENT);
        long failedEmails = countByStatus(emails, EmailStatus.FAILED);
        long pendingEmails = countByStatus(emails, EmailStatus.PENDING);

        return new DateRangeStatisticsDTO(
                dateFrom,
                dateTo,
                totalEmails,
                sentEmails,
                failedEmails,
                pendingEmails
        );
    }

    public DateRangeStatisticsDTO getStatisticsLast30Days(AccessContext context) {
        LocalDateTime dateTo = LocalDateTime.now();
        LocalDateTime dateFrom = dateTo.minusDays(30);

        logger.info(
                "Запрос статистики за последние 30 дней: workspaceId={}, role={}, managerId={}, eventId={}",
                context.getWorkspaceId(),
                context.getRole(),
                context.getManagerId(),
                context.getEventId()
        );

        return getStatisticsByDateRange(dateFrom, dateTo, context);
    }

    public DateRangeStatisticsDTO getStatisticsForToday(AccessContext context) {
        LocalDateTime dateTo = LocalDateTime.now();
        LocalDateTime dateFrom = dateTo.toLocalDate().atStartOfDay();

        logger.info(
                "Запрос статистики за сегодня: workspaceId={}, role={}, managerId={}, eventId={}",
                context.getWorkspaceId(),
                context.getRole(),
                context.getManagerId(),
                context.getEventId()
        );

        return getStatisticsByDateRange(dateFrom, dateTo, context);
    }

    /**
     * Старый метод оставлен для совместимости.
     * Во frontend / CRM лучше использовать getEmailStatistics(context).
     */
    public SystemStatisticsDTO getEmailStatistics() {
        logger.warn("Вызван getEmailStatistics без AccessContext. Метод оставлен только для совместимости.");

        long totalEmails = emailRepository.count();
        long sentEmails = emailRepository.countByStatus(EmailStatus.SENT);
        long failedEmails = emailRepository.countByStatus(EmailStatus.FAILED);
        long pendingEmails = emailRepository.countByStatus(EmailStatus.PENDING);

        return new SystemStatisticsDTO(
                totalEmails,
                sentEmails,
                failedEmails,
                pendingEmails
        );
    }

    /**
     * Старый метод оставлен для совместимости.
     */
    public List<ManagerStatisticsDTO> getStatisticsByManager() {
        logger.warn("Вызван getStatisticsByManager без AccessContext. Метод оставлен только для совместимости.");

        List<Email> emails = emailRepository.findAll();

        Map<String, List<Email>> emailsByManager = emails.stream()
                .filter(email -> email.getManagerId() != null)
                .collect(Collectors.groupingBy(Email::getManagerId));

        return emailsByManager.entrySet()
                .stream()
                .map(entry -> buildManagerStatistics(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(ManagerStatisticsDTO::getManagerId))
                .toList();
    }

    /**
     * Старый метод оставлен для совместимости.
     */
    public ManagerStatisticsDTO getStatisticsByManagerId(String managerId) {
        logger.warn("Вызван getStatisticsByManagerId без AccessContext. Метод оставлен только для совместимости.");

        List<Email> managerEmails = emailRepository.findByManagerId(managerId);

        if (managerEmails.isEmpty()) {
            throw new IllegalArgumentException("Менеджер не найден: " + managerId);
        }

        return buildManagerStatistics(managerId, managerEmails);
    }

    /**
     * Старый метод оставлен для совместимости.
     */
    public DateRangeStatisticsDTO getStatisticsByDateRange(
            LocalDateTime dateFrom,
            LocalDateTime dateTo
    ) {
        logger.warn("Вызван getStatisticsByDateRange без AccessContext. Метод оставлен только для совместимости.");

        validateDateRange(dateFrom, dateTo);

        List<Email> emails = emailRepository.findAll()
                .stream()
                .filter(email -> isEmailInDateRange(email, dateFrom, dateTo))
                .toList();

        long totalEmails = emails.size();
        long sentEmails = countByStatus(emails, EmailStatus.SENT);
        long failedEmails = countByStatus(emails, EmailStatus.FAILED);
        long pendingEmails = countByStatus(emails, EmailStatus.PENDING);

        return new DateRangeStatisticsDTO(
                dateFrom,
                dateTo,
                totalEmails,
                sentEmails,
                failedEmails,
                pendingEmails
        );
    }

    /**
     * Старый метод оставлен для совместимости.
     */
    public DateRangeStatisticsDTO getStatisticsLast30Days() {
        LocalDateTime dateTo = LocalDateTime.now();
        LocalDateTime dateFrom = dateTo.minusDays(30);

        return getStatisticsByDateRange(dateFrom, dateTo);
    }

    /**
     * Старый метод оставлен для совместимости.
     */
    public DateRangeStatisticsDTO getStatisticsForToday() {
        LocalDateTime dateTo = LocalDateTime.now();
        LocalDateTime dateFrom = dateTo.toLocalDate().atStartOfDay();

        return getStatisticsByDateRange(dateFrom, dateTo);
    }

    private List<Email> getAccessibleEmails(AccessContext context) {
        return emailRepository.findAll()
                .stream()
                .filter(email -> emailAccessService.canAccessEmail(email, context))
                .toList();
    }

    private void checkCanAccessManagerStatistics(
            String targetManagerId,
            AccessContext context
    ) {
        if (targetManagerId == null || targetManagerId.isBlank()) {
            throw new IllegalArgumentException("managerId is required");
        }

        if (context.getRole() == UserRole.MANAGER
                && !targetManagerId.equals(context.getManagerId())) {
            throw new AccessDeniedException("Access denied to manager statistics");
        }
    }

    private ManagerStatisticsDTO buildManagerStatistics(
            String managerId,
            List<Email> emails
    ) {
        String managerName = emails.stream()
                .map(Email::getManagerName)
                .filter(name -> name != null && !name.isBlank())
                .findFirst()
                .orElse("UNKNOWN");

        long totalEmails = emails.size();
        long sentEmails = countByStatus(emails, EmailStatus.SENT);
        long pendingEmails = countByStatus(emails, EmailStatus.PENDING);

        return new ManagerStatisticsDTO(
                managerId,
                managerName,
                totalEmails,
                sentEmails,
                pendingEmails
        );
    }

    private long countByStatus(List<Email> emails, EmailStatus status) {
        return emails.stream()
                .filter(email -> email.getStatus() == status)
                .count();
    }

    private boolean isEmailInDateRange(
            Email email,
            LocalDateTime dateFrom,
            LocalDateTime dateTo
    ) {
        LocalDateTime emailDate = resolveEmailDate(email);

        if (emailDate == null) {
            return false;
        }

        return !emailDate.isBefore(dateFrom)
                && !emailDate.isAfter(dateTo);
    }

    private LocalDateTime resolveEmailDate(Email email) {
        if (email.getCreatedAt() != null) {
            return email.getCreatedAt();
        }

        if (email.getSentAt() != null) {
            return email.getSentAt();
        }

        if (email.getReceivedAt() != null) {
            return email.getReceivedAt();
        }

        if (email.getScheduledAt() != null) {
            return email.getScheduledAt();
        }

        return null;
    }

    private void validateDateRange(
            LocalDateTime dateFrom,
            LocalDateTime dateTo
    ) {
        if (dateFrom == null || dateTo == null) {
            throw new IllegalArgumentException("dateFrom и dateTo обязательны");
        }

        if (dateFrom.isAfter(dateTo)) {
            logger.warn("Некорректный диапазон дат: {} > {}", dateFrom, dateTo);
            throw new IllegalArgumentException("dateFrom не должен быть позже dateTo");
        }
    }
}