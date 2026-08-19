package com.example.salesreport;

import com.example.salesreport.service.PdfReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.mail.host=localhost",
        "spring.mail.port=2525",
        "app.report.scheduler-cron=0 0 0 31 2 *"
})
class SalesReportApplicationTests {
    @Autowired
    private PdfReportService pdfReportService;

    @Test
    void contextLoadsAndPdfIsGenerated() {
        byte[] pdf = pdfReportService.generate(YearMonth.of(2025, 3));
        assertTrue(pdf.length > 1000);
        assertTrue(new String(pdf, 0, 4).equals("%PDF"));
    }
}
