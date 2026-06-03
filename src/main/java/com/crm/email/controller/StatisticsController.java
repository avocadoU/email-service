package com.crm.email.controller;

import com.crm.email.access.AccessContext;
import com.crm.email.dto.DateRangeStatisticsDTO;
import com.crm.email.dto.ManagerStatisticsDTO;
import com.crm.email.dto.SystemStatisticsDTO;
import com.crm.email.service.StatisticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private static final Logger logger = LoggerFactory.getLogger(StatisticsController.class);

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/emails")
    public ResponseEntity<SystemStatisticsDTO> getEmailStatistics(
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/statistics/emails - workspaceId={}, role={}, managerId={}, eventId={}",
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return ResponseEntity.ok(
                statisticsService.getEmailStatistics(context)
        );
    }

    @GetMapping("/managers")
    public ResponseEntity<List<ManagerStatisticsDTO>> getStatisticsByManager(
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/statistics/managers - workspaceId={}, role={}, managerId={}, eventId={}",
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return ResponseEntity.ok(
                statisticsService.getStatisticsByManager(context)
        );
    }

    @GetMapping("/managers/{targetManagerId}")
    public ResponseEntity<ManagerStatisticsDTO> getStatisticsByManagerId(
            @PathVariable String targetManagerId,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/statistics/managers/{} - workspaceId={}, role={}, currentManagerId={}, eventId={}",
                targetManagerId,
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return ResponseEntity.ok(
                statisticsService.getStatisticsByManagerId(
                        targetManagerId,
                        context
                )
        );
    }

    @GetMapping("/date-range")
    public ResponseEntity<DateRangeStatisticsDTO> getStatisticsByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo,
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/statistics/date-range - period: {} -> {}, workspaceId={}, role={}, managerId={}, eventId={}",
                dateFrom,
                dateTo,
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return ResponseEntity.ok(
                statisticsService.getStatisticsByDateRange(
                        dateFrom,
                        dateTo,
                        context
                )
        );
    }

    @GetMapping("/last-30-days")
    public ResponseEntity<DateRangeStatisticsDTO> getStatisticsLast30Days(
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/statistics/last-30-days - workspaceId={}, role={}, managerId={}, eventId={}",
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return ResponseEntity.ok(
                statisticsService.getStatisticsLast30Days(context)
        );
    }

    @GetMapping("/today")
    public ResponseEntity<DateRangeStatisticsDTO> getStatisticsForToday(
            @RequestParam String workspaceId,
            @RequestParam String role,
            @RequestParam String managerId,
            @RequestParam(required = false) String eventId
    ) {
        logger.info(
                "GET /api/statistics/today - workspaceId={}, role={}, managerId={}, eventId={}",
                workspaceId,
                role,
                managerId,
                eventId
        );

        AccessContext context = new AccessContext(
                workspaceId,
                eventId,
                managerId,
                role
        );

        return ResponseEntity.ok(
                statisticsService.getStatisticsForToday(context)
        );
    }
}