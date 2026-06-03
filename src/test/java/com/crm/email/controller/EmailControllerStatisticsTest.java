package com.crm.email.controller;

import com.crm.email.model.Email;
import com.crm.email.model.enums.EmailStatus;
import com.crm.email.repository.EmailRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class EmailControllerStatisticsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmailRepository emailRepository;

    @BeforeEach
    void setUp() {
        emailRepository.deleteAll();
        createTestEmails();
    }

    private void createTestEmails() {
        Email email1 = new Email();
        email1.setMessageId("msg1@test.ru");
        email1.setFromEmail("sender@test.ru");
        email1.setToEmail("user1@test.ru");
        email1.setSubject("Test Email");
        email1.setBody("Test Body");
        email1.setManagerId("1");
        email1.setManagerName("Иван");
        email1.setStatus(EmailStatus.SENT);
        email1.setCreatedAt(LocalDateTime.now());
        emailRepository.save(email1);

        Email email2 = new Email();
        email2.setMessageId("msg2@test.ru");
        email2.setFromEmail("sender@test.ru");
        email2.setToEmail("user2@test.ru");
        email2.setSubject("Test Email 2");
        email2.setBody("Test Body 2");
        email2.setManagerId("1");
        email2.setManagerName("Иван");
        email2.setStatus(EmailStatus.FAILED);
        email2.setCreatedAt(LocalDateTime.now());
        emailRepository.save(email2);
    }

    @Test
    void testGetOverallStatistics() throws Exception {
        mockMvc.perform(get("/api/emails/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmails").value(2))
                .andExpect(jsonPath("$.sentEmails").value(1))
                .andExpect(jsonPath("$.failedEmails").value(1))
                .andExpect(jsonPath("$.successRate").value(50.0));
    }

    @Test
    void testGetManagersStatistics() throws Exception {
        mockMvc.perform(get("/api/emails/stats/managers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].managerId").value(1))
                .andExpect(jsonPath("$[0].managerName").value("Иван"))
                .andExpect(jsonPath("$[0].totalEmails").value(2));
    }

    @Test
    void testGetManagerStatistics() throws Exception {
        mockMvc.perform(get("/api/emails/stats/manager/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.managerId").value(1))
                .andExpect(jsonPath("$.managerName").value("Иван"))
                .andExpect(jsonPath("$.totalEmails").value(2))
                .andExpect(jsonPath("$.sentEmails").value(1))
                .andExpect(jsonPath("$.failedEmails").value(1));
    }

    @Test
    void testGetLast30DaysStatistics() throws Exception {
        mockMvc.perform(get("/api/emails/stats/last-30-days"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmails").value(2))
                .andExpect(jsonPath("$.dateFrom").exists())
                .andExpect(jsonPath("$.dateTo").exists());
    }

    @Test
    void testGetTodayStatistics() throws Exception {
        mockMvc.perform(get("/api/emails/stats/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmails").value(2))
                .andExpect(jsonPath("$.dateFrom").exists())
                .andExpect(jsonPath("$.dateTo").exists());
    }

    @Test
    void testGetDateRangeStatistics() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        String from = now.minusDays(1).toString();
        String to = now.plusDays(1).toString();

        mockMvc.perform(get("/api/emails/stats/date-range")
                .param("from", from)
                .param("to", to))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEmails").value(2));
    }
}
