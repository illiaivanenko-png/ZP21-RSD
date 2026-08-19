package com.example.salesreport.controller;

import com.example.salesreport.dto.EmailReportRequest;
import com.example.salesreport.service.EmailReportService;
import com.example.salesreport.service.PdfReportService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final PdfReportService pdfReportService;
    private final EmailReportService emailReportService;

    public ReportController(
            PdfReportService pdfReportService,
            EmailReportService emailReportService) {

        this.pdfReportService = pdfReportService;
        this.emailReportService = emailReportService;
    }

    /*
     * =========================================================
     * 1. PDF ЗА МІСЯЦЬ
     *
     * GET /reports/sales.pdf?month=2026-08
     *
     * PDF відкривається прямо в браузері.
     * =========================================================
     */
    @GetMapping(
            value = "/sales.pdf",
            params = "month",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> salesPdfByMonth(
            @RequestParam YearMonth month) {

        byte[] pdf = pdfReportService.generate(month);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename("sales-report-" + month + ".pdf")
                                .build()
                                .toString()
                )
                .body(pdf);
    }


    /*
     * =========================================================
     * 2. PDF ЗА ДОВІЛЬНИЙ ПЕРІОД
     *
     * GET /reports/sales.pdf?from=2026-08-01&to=2026-08-19
     *
     * Дати передаються у форматі:
     * YYYY-MM-DD
     * =========================================================
     */
    @GetMapping(
            value = "/sales.pdf",
            params = {"from", "to"},
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> salesPdfByPeriod(
            @RequestParam LocalDate from,
            @RequestParam LocalDate to) {

        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "Параметр 'from' не може бути пізніше за 'to'"
            );
        }

        byte[] pdf = pdfReportService.generate(from, to);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(
                                        "sales-report-" + from + "-to-" + to + ".pdf"
                                )
                                .build()
                                .toString()
                )
                .body(pdf);
    }


    /*
     * =========================================================
     * 3. ВІДПРАВКА PDF НА EMAIL
     *
     * POST /reports/email
     *
     * Через JSON:
     *
     * {
     *   "month": "2026-08",
     *   "recipients": [
     *      "example@gmail.com"
     *   ]
     * }
     * =========================================================
     */
    @PostMapping("/email")
    public Map<String, Object> email(
            @Valid @RequestBody EmailReportRequest request) {

        emailReportService.send(
                request.month(),
                request.recipients()
        );

        return Map.of(
                "status", "sent",
                "month", request.month(),
                "recipients", request.recipients()
        );
    }


    /*
     * =========================================================
     * 4. ВІДПРАВКА PDF НА EMAIL ЧЕРЕЗ QUERY PARAMETERS
     *
     * POST /reports/email?month=2026-08&to=test@gmail.com
     * =========================================================
     */
    @PostMapping(
            value = "/email",
            params = "month"
    )
    public Map<String, Object> emailByQuery(
            @RequestParam YearMonth month,
            @RequestParam(required = false, name = "to") String to) {

        if (to == null || to.isBlank()) {
            throw new IllegalArgumentException(
                    "Parameter 'to' is required when request body is not used"
            );
        }

        var recipients = java.util.Arrays.stream(to.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();

        emailReportService.send(month, recipients);

        return Map.of(
                "status", "sent",
                "month", month,
                "recipients", recipients
        );
    }
}