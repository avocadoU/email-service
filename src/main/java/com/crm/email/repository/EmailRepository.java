package com.crm.email.repository;

import com.crm.email.model.Email;
import com.crm.email.model.enums.EmailStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmailRepository extends JpaRepository<Email, Long> {

    List<Email> findByStatus(EmailStatus status);

    Page<Email> findByStatus(EmailStatus status, Pageable pageable);

    @Query("SELECT e FROM Email e WHERE e.status = :status AND e.scheduledAt IS NOT NULL AND e.scheduledAt <= :now")
    List<Email> findPendingEmailsToSend(@Param("status") EmailStatus status,
                                        @Param("now") LocalDateTime now);

    List<Email> findByManagerId(String managerId);

    Page<Email> findByManagerId(String managerId, Pageable pageable);

    long countByManagerId(String managerId);

    Optional<Email> findByMessageId(String messageId);

    List<Email> findByToEmail(String toEmail);

    List<Email> findByFromEmail(String fromEmail);

    long countByStatus(EmailStatus status);

    long countByStatusAndManagerId(EmailStatus status, String managerId);

    @Query("SELECT COUNT(e) FROM Email e WHERE e.createdAt BETWEEN :dateFrom AND :dateTo")
    long countEmailsByDateRange(@Param("dateFrom") LocalDateTime dateFrom,
                                @Param("dateTo") LocalDateTime dateTo);

    @Query("SELECT COUNT(e) FROM Email e WHERE e.status = :status AND e.createdAt BETWEEN :dateFrom AND :dateTo")
    long countEmailsByStatusAndDateRange(@Param("status") EmailStatus status,
                                         @Param("dateFrom") LocalDateTime dateFrom,
                                         @Param("dateTo") LocalDateTime dateTo);

    @Query("SELECT DISTINCT e.managerId FROM Email e ORDER BY e.managerId")
    List<Long> findAllManagerIds();

    Optional<Email> findFirstByManagerId(String managerId);

    List<Email> findByThreadId(Long threadId);
}