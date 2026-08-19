package com.example.salesreport.scheduler;

import com.example.salesreport.service.EmailReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;

@Component
public class MonthlyReportScheduler {
    private static final Logger log = LoggerFactory.getLogger(MonthlyReportScheduler.class);

    private final EmailReportService emailReportService;
    private final String recipients;

    public MonthlyReportScheduler(EmailReportService emailReportService,
                                   @Value("${app.report.recipients:}") String recipients) {
        this.emailReportService = emailReportService;
        this.recipients = recipients;
    }

    @Scheduled(cron = "${app.report.scheduler-cron:0 0 8 1 * *}")
    public void sendPreviousMonthReport() {
        if (recipients == null || recipients.isBlank()) {
            log.warn("Monthly scheduler skipped: app.report.recipients is not configured.");
            return;
        }
        YearMonth previousMonth = YearMonth.from(LocalDate.now()).minusMonths(1);
        List<String> to = Arrays.stream(recipients.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
        if (to.isEmpty()) return;

        try {
            emailReportService.send(previousMonth, to);
            log.info("Monthly sales report for {} sent to {}", previousMonth, to);
        } catch (Exception e) {
            log.error("Monthly report failed for {}: {}", previousMonth, e.getMessage(), e);
        }
    }
}
