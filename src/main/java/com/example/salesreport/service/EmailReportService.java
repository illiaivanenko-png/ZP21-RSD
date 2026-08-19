package com.example.salesreport.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.time.YearMonth;
import java.util.List;

@Service
public class EmailReportService {
    private final JavaMailSender mailSender;
    private final PdfReportService pdfReportService;
    private final String from;

    public EmailReportService(JavaMailSender mailSender, PdfReportService pdfReportService,
                              @Value("${app.mail.from:}") String from) {
        this.mailSender = mailSender;
        this.pdfReportService = pdfReportService;
        this.from = from;
    }

    public void send(YearMonth month, List<String> recipients) {
        byte[] pdf = pdfReportService.generate(month);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (from != null && !from.isBlank()) {
                helper.setFrom(from);
            }
            helper.setTo(recipients.toArray(String[]::new));
            helper.setSubject("Звіт про продажі за " + month);
            helper.setText("Добрий день!\n\nУ вкладенні PDF-звіт про продажі за " + month + ".\n\nСистема генерації звітів.");
            helper.addAttachment("sales-report-" + month + ".pdf", new ByteArrayResource(pdf));
            mailSender.send(message);
        } catch (Exception e) {
            throw new IllegalStateException("Не вдалося надіслати PDF на email: " + e.getMessage(), e);
        }
    }
}
