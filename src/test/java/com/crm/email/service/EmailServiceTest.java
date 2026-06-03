package com.crm.email.service;

import com.crm.email.dto.SendEmailRequest;
import com.crm.email.model.Email;
import com.crm.email.model.enums.EmailStatus;
import com.crm.email.repository.EmailRepository;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private EmailRepository emailRepository;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MimeMessage mimeMessage;

    @InjectMocks
    private EmailService emailService;

    private SendEmailRequest validRequest;
    private Email savedEmail;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "fromEmail", "noreply@crm.com");

        validRequest = new SendEmailRequest();
        validRequest.setToEmail("test@example.com");
        validRequest.setSubject("Test Subject");
        validRequest.setBody("Test Body");
        validRequest.setManagerId("1");
        validRequest.setManagerName("Ivan Petrov");

        savedEmail = new Email();
        savedEmail.setId(1L);
        savedEmail.setToEmail("test@example.com");
        savedEmail.setSubject("Test Subject");
        savedEmail.setBody("Test Body");
        savedEmail.setManagerId("1");
        savedEmail.setManagerName("Ivan Petrov");
        savedEmail.setStatus(EmailStatus.PENDING);
        savedEmail.setCreatedAt(LocalDateTime.now());
        savedEmail.setMessageId("test-message-id@crm-beste.ru");
        savedEmail.setFromEmail("noreply@crm.com");
    }

    @Test
    void sendEmail_ShouldSendAndSaveEmail_WhenValidRequest() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(emailRepository.save(any(Email.class))).thenReturn(savedEmail);

        Email result = emailService.sendEmail(validRequest);

        assertNotNull(result);
        verify(emailRepository, atLeastOnce()).save(any(Email.class));
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendEmail_ShouldAppendSignature_WhenBodyContainsNoSignature() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(emailRepository.save(any(Email.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Email result = emailService.sendEmail(validRequest);

        assertNotNull(result);
        assertTrue(result.getBody().contains("С уважением"));
        assertTrue(result.getBody().contains(validRequest.getManagerName()));
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void sendEmail_ShouldSetStatusToFailed_WhenMailExceptionOccurs() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(emailRepository.save(any(Email.class))).thenReturn(savedEmail);
        doThrow(new RuntimeException("SMTP connection failed")).when(mailSender).send(any(MimeMessage.class));

        Email result = emailService.sendEmail(validRequest);

        assertEquals(EmailStatus.FAILED, result.getStatus());
        assertNotNull(result.getErrorMessage());
    }

    @Test
    void scheduleEmail_ShouldCreateEmailWithPendingStatus() {
        LocalDateTime scheduledAt = LocalDateTime.now().plusHours(1);
        when(emailRepository.save(any(Email.class))).thenReturn(savedEmail);

        Email result = emailService.scheduleEmail(validRequest, scheduledAt);

        assertNotNull(result);
        assertEquals(EmailStatus.PENDING, result.getStatus());
        verify(emailRepository, atLeastOnce()).save(any(Email.class));
    }

    @Test
    void getEmailById_ShouldReturnEmail_WhenExists() {
        when(emailRepository.findById(1L)).thenReturn(Optional.of(savedEmail));

        Optional<Email> result = emailService.getEmailById(1L);

        assertTrue(result.isPresent());
        assertEquals(savedEmail.getId(), result.get().getId());
    }

    @Test
    void getEmailById_ShouldReturnEmpty_WhenNotExists() {
        when(emailRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<Email> result = emailService.getEmailById(99L);

        assertFalse(result.isPresent());
    }

    @Test
    void retryFailedEmail_ShouldSendAgain_WhenEmailExistsAndStatusFailed() throws Exception {
        Email failedEmail = new Email();
        failedEmail.setId(1L);
        failedEmail.setStatus(EmailStatus.FAILED);
        failedEmail.setToEmail("test@example.com");
        failedEmail.setFromEmail("noreply@crm.com");
        failedEmail.setSubject("Test");
        failedEmail.setBody("Body");
        failedEmail.setManagerId("1");
        failedEmail.setManagerName("Ivan");
        failedEmail.setMessageId("failed@crm-beste.ru");

        when(emailRepository.findById(1L)).thenReturn(Optional.of(failedEmail));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(emailRepository.save(any(Email.class))).thenReturn(failedEmail);

        Optional<Email> result = emailService.retryFailedEmail(1L);

        assertTrue(result.isPresent());
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void retryFailedEmail_ShouldReturnEmpty_WhenEmailNotExists() {
        when(emailRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<Email> result = emailService.retryFailedEmail(99L);

        assertFalse(result.isPresent());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void retryFailedEmail_ShouldReturnEmpty_WhenEmailStatusIsNotFailed() {
        when(emailRepository.findById(1L)).thenReturn(Optional.of(savedEmail));

        Optional<Email> result = emailService.retryFailedEmail(1L);

        assertFalse(result.isPresent());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void processPendingEmails_ShouldSendScheduledEmails() throws Exception {
        Email pendingEmail = new Email();
        pendingEmail.setId(1L);
        pendingEmail.setStatus(EmailStatus.PENDING);
        pendingEmail.setToEmail("test@example.com");
        pendingEmail.setFromEmail("noreply@crm.com");
        pendingEmail.setSubject("Scheduled");
        pendingEmail.setBody("Body");
        pendingEmail.setManagerId("1");
        pendingEmail.setManagerName("Ivan");
        pendingEmail.setMessageId("scheduled@crm-beste.ru");

        List<Email> pendingEmails = List.of(pendingEmail);

        when(emailRepository.findPendingEmailsToSend(eq(EmailStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(pendingEmails);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(emailRepository.save(any(Email.class))).thenReturn(pendingEmail);

        emailService.processPendingEmails();

        verify(mailSender, times(1)).send(any(MimeMessage.class));
        verify(emailRepository, atLeastOnce()).save(any(Email.class));
    }

    @Test
    void processPendingEmails_ShouldDoNothing_WhenNoPendingEmails() {
        when(emailRepository.findPendingEmailsToSend(eq(EmailStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of());

        emailService.processPendingEmails();

        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void getAllEmails_ShouldReturnPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Email> expectedPage = new PageImpl<>(List.of(savedEmail));
        when(emailRepository.findAll(pageable)).thenReturn(expectedPage);

        Page<Email> result = emailService.getAllEmails(pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void getEmailByMessageId_ShouldReturnEmail_WhenExists() {
        when(emailRepository.findByMessageId("test@crm-beste.ru")).thenReturn(Optional.of(savedEmail));

        Optional<Email> result = emailService.getEmailByMessageId("test@crm-beste.ru");

        assertTrue(result.isPresent());
    }

    @Test
    void getEmailByMessageId_ShouldReturnEmpty_WhenNotExists() {
        when(emailRepository.findByMessageId("not-exists")).thenReturn(Optional.empty());

        Optional<Email> result = emailService.getEmailByMessageId("not-exists");

        assertFalse(result.isPresent());
    }

    @Test
    void getEmailsByStatus_ShouldReturnList() {
        when(emailRepository.findByStatus(EmailStatus.SENT)).thenReturn(List.of(savedEmail));

        List<Email> result = emailService.getEmailsByStatus(EmailStatus.SENT);

        assertEquals(1, result.size());
    }

    @Test
    void getEmailsByStatus_WithPageable_ShouldReturnPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Email> expectedPage = new PageImpl<>(List.of(savedEmail));
        when(emailRepository.findByStatus(EmailStatus.SENT, pageable)).thenReturn(expectedPage);

        Page<Email> result = emailService.getEmailsByStatus(EmailStatus.SENT, pageable);

        assertNotNull(result);
    }

    @Test
    void getEmailsByManager_ShouldReturnList() {
        when(emailRepository.findByManagerId("1")).thenReturn(List.of(savedEmail));

        List<Email> result = emailService.getEmailsByManager("1");

        assertEquals(1, result.size());
    }

    @Test
    void getEmailsByManager_WithPageable_ShouldReturnPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Email> expectedPage = new PageImpl<>(List.of(savedEmail));
        when(emailRepository.findByManagerId("1", pageable)).thenReturn(expectedPage);

        Page<Email> result = emailService.getEmailsByManager("1", pageable);

        assertNotNull(result);
    }

    @Test
    void getEmailsByToEmail_ShouldReturnList() {
        when(emailRepository.findByToEmail("test@example.com")).thenReturn(List.of(savedEmail));

        List<Email> result = emailService.getEmailsByToEmail("test@example.com");

        assertEquals(1, result.size());
    }

    @Test
    void getEmailsByFromEmail_ShouldReturnList() {
        when(emailRepository.findByFromEmail("noreply@crm.com")).thenReturn(List.of(savedEmail));

        List<Email> result = emailService.getEmailsByFromEmail("noreply@crm.com");

        assertEquals(1, result.size());
    }

    @Test
    void processPendingEmails_ShouldProcessOnlyEmailsWithScheduledAtInPast() throws Exception {
        Email futureEmail = new Email();
        futureEmail.setId(2L);
        futureEmail.setStatus(EmailStatus.PENDING);
        futureEmail.setScheduledAt(LocalDateTime.now().plusHours(1));
        futureEmail.setToEmail("future@example.com");
        futureEmail.setFromEmail("noreply@crm.com");
        futureEmail.setSubject("Future");
        futureEmail.setBody("Body");
        futureEmail.setManagerId("1");
        futureEmail.setManagerName("Ivan");
        futureEmail.setMessageId("future@crm-beste.ru");

        Email pastEmail = new Email();
        pastEmail.setId(3L);
        pastEmail.setStatus(EmailStatus.PENDING);
        pastEmail.setScheduledAt(LocalDateTime.now().minusMinutes(5));
        pastEmail.setToEmail("past@example.com");
        pastEmail.setFromEmail("noreply@crm.com");
        pastEmail.setSubject("Past");
        pastEmail.setBody("Body");
        pastEmail.setManagerId("1");
        pastEmail.setManagerName("Ivan");
        pastEmail.setMessageId("past@crm-beste.ru");

        when(emailRepository.findPendingEmailsToSend(eq(EmailStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(pastEmail));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(emailRepository.save(any(Email.class))).thenReturn(pastEmail);

        emailService.processPendingEmails();

        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }
}