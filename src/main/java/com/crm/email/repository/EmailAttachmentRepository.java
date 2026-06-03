package com.crm.email.repository;

import com.crm.email.model.EmailAttachment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmailAttachmentRepository extends JpaRepository<EmailAttachment, Long> {

    List<EmailAttachment> findByEmailId(Long emailId);

    Page<EmailAttachment> findByEmailId(Long emailId, Pageable pageable);

    void deleteByEmailId(Long emailId);
}