package com.example.salesreport.service;

import com.example.salesreport.model.Sale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PdfReportService {

    private static final float MARGIN = 36;
    private static final float ROW_H = 17;
    private static final int ROWS_PER_PAGE = 22;

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final SaleService saleService;

    public PdfReportService(SaleService saleService) {
        this.saleService = saleService;
    }

    // =========================================================
    // Звіт за місяць
    // =========================================================

    public byte[] generate(YearMonth month) {

        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();

        return generate(from, to, "Період: " + month);
    }

    // =========================================================
    // Звіт за довільний період
    // =========================================================

    public byte[] generate(LocalDate from, LocalDate to) {

        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "Дата from не може бути пізніше за дату to"
            );
        }

        String period =
                "Період: " +
                        DATE.format(from) +
                        " – " +
                        DATE.format(to);

        return generate(from, to, period);
    }

    // =========================================================
    // Основна генерація PDF
    // =========================================================

    private byte[] generate(
            LocalDate from,
            LocalDate to,
            String periodText) {

        List<Sale> sales = saleService.find(null, null)
                .stream()
                .filter(s -> !s.date().isBefore(from))
                .filter(s -> !s.date().isAfter(to))
                .toList();

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream out = new ByteArrayOutputStream()
        ) {

            PDFont font = loadFont(document);
            PDFont bold = font;

            int totalTablePages = Math.max(
                    1,
                    (int) Math.ceil(
                            sales.size() / (double) ROWS_PER_PAGE
                    )
            );

            float lastY = 0;
            int index = 0;

            // =================================================
            // Таблиця
            // =================================================

            for (int pageNo = 0;
                 pageNo < totalTablePages;
                 pageNo++) {

                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);

                try (
                        PDPageContentStream cs =
                                new PDPageContentStream(document, page)
                ) {

                    float y =
                            PDRectangle.A4.getHeight() - MARGIN;

                    if (pageNo == 0) {

                        y = drawTitle(
                                cs,
                                font,
                                bold,
                                periodText,
                                sales,
                                y
                        );

                        y = drawTableHeading(
                                cs,
                                font,
                                y
                        );

                    } else {

                        write(
                                cs,
                                font,
                                11,
                                MARGIN,
                                y,
                                "1. Деталізація продажів (продовження)"
                        );

                        y = drawTableHeading(
                                cs,
                                font,
                                y - 18
                        );
                    }

                    int end = Math.min(
                            index + ROWS_PER_PAGE,
                            sales.size()
                    );

                    for (; index < end; index++) {

                        drawRow(
                                cs,
                                font,
                                row(sales.get(index)),
                                y,
                                false
                        );

                        y -= ROW_H;
                    }

                    lastY = y;
                }
            }

            // =================================================
            // Підсумки + діаграма
            // =================================================

            PDPage lastPage =
                    document.getPage(
                            document.getNumberOfPages() - 1
                    );

            float summaryY =
                    lastY > 360 ? lastY : 390;

            if (lastY <= 360) {

                lastPage = new PDPage(PDRectangle.A4);

                document.addPage(lastPage);

                summaryY =
                        PDRectangle.A4.getHeight() - MARGIN;
            }

            try (
                    PDPageContentStream cs =
                            new PDPageContentStream(
                                    document,
                                    lastPage,
                                    PDPageContentStream.AppendMode.APPEND,
                                    true,
                                    true
                            )
            ) {

                drawSummaryAndChart(
                        cs,
                        font,
                        sales,
                        summaryY
                );
            }

            // =================================================
            // Нумерація сторінок
            // =================================================

            int pages = document.getNumberOfPages();

            for (int i = 0; i < pages; i++) {

                try (
                        PDPageContentStream cs =
                                new PDPageContentStream(
                                        document,
                                        document.getPage(i),
                                        PDPageContentStream.AppendMode.APPEND,
                                        true,
                                        true
                                )
                ) {

                    write(
                            cs,
                            font,
                            7,
                            MARGIN,
                            22,
                            "Генератор PDF-звітів • Сторінка "
                                    + (i + 1)
                                    + " з "
                                    + pages
                    );
                }
            }

            document.save(out);

            return out.toByteArray();

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Unable to generate PDF report",
                    e
            );
        }
    }

    // =========================================================
    // Шрифт
    // =========================================================

    private PDFont loadFont(PDDocument document)
            throws IOException {

        ClassPathResource resource =
                new ClassPathResource(
                        "fonts/DejaVuSans.ttf"
                );

        return PDType0Font.load(
                document,
                resource.getInputStream(),
                true
        );
    }

    // =========================================================
    // Заголовок
    // =========================================================

    private float drawTitle(
            PDPageContentStream cs,
            PDFont font,
            PDFont bold,
            String periodText,
            List<Sale> sales,
            float y
    ) throws IOException {

        write(
                cs,
                bold,
                18,
                MARGIN,
                y,
                "ЗВІТ ПРО ПРОДАЖІ"
        );

        y -= 24;

        write(
                cs,
                font,
                11,
                MARGIN,
                y,
                periodText
        );

        y -= 17;

        write(
                cs,
                font,
                8.5f,
                MARGIN,
                y,
                "REST API / PDF / Email"
        );

        y -= 22;

        BigDecimal total =
                sales.stream()
                        .map(Sale::amount)
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        write(
                cs,
                bold,
                9.5f,
                MARGIN,
                y,
                "Кількість продажів: "
                        + sales.size()
                        + "    Загальна сума: "
                        + money(total)
        );

        return y - 22;
    }

    // =========================================================
    // Заголовок таблиці
    // =========================================================

    private float drawTableHeading(
            PDPageContentStream cs,
            PDFont font,
            float y
    ) throws IOException {

        write(
                cs,
                font,
                11,
                MARGIN,
                y,
                "1. Деталізація продажів"
        );

        y -= 18;

        drawRow(
                cs,
                font,
                new String[]{
                        "ID",
                        "Товар",
                        "Регіон",
                        "Менеджер",
                        "Сума",
                        "Дата"
                },
                y,
                true
        );

        return y - ROW_H;
    }

    // =========================================================
    // Рядок таблиці
    // =========================================================

    private void drawRow(
            PDPageContentStream cs,
            PDFont font,
            String[] cells,
            float y,
            boolean header
    ) throws IOException {

        float[] widths = {
                28,
                120,
                65,
                75,
                70,
                70
        };

        float x = MARGIN;

        for (int i = 0; i < widths.length; i++) {

            cs.addRect(
                    x,
                    y - ROW_H,
                    widths[i],
                    ROW_H
            );

            cs.stroke();

            write(
                    cs,
                    font,
                    header ? 7.5f : 7,
                    x + 3,
                    y - 11,
                    cells[i]
            );

            x += widths[i];
        }
    }

    // =========================================================
    // Дані рядка
    // =========================================================

    private String[] row(Sale sale) {

        return new String[]{
                String.valueOf(sale.id()),
                truncate(sale.product(), 21),
                sale.region(),
                sale.manager(),
                money(sale.amount()),
                DATE.format(sale.date())
        };
    }

    // =========================================================
    // Підсумки
    // =========================================================

    private void drawSummaryAndChart(
            PDPageContentStream cs,
            PDFont font,
            List<Sale> sales,
            float y
    ) throws IOException {

        write(
                cs,
                font,
                11,
                MARGIN,
                y,
                "2. Підсумки за регіонами та менеджерами"
        );

        y -= 18;

        Map<String, BigDecimal> byRegion =
                new LinkedHashMap<>();

        Map<String, BigDecimal> byManager =
                new LinkedHashMap<>();

        for (Sale sale : sales) {

            byRegion.merge(
                    sale.region(),
                    sale.amount(),
                    BigDecimal::add
            );

            byManager.merge(
                    sale.manager(),
                    sale.amount(),
                    BigDecimal::add
            );
        }

        // =====================================================
        // Регіони
        // =====================================================

        write(
                cs,
                font,
                9.5f,
                MARGIN,
                y,
                "За регіонами:"
        );

        y -= 14;

        if (byRegion.isEmpty()) {

            write(
                    cs,
                    font,
                    8.5f,
                    MARGIN + 8,
                    y,
                    "За вибраний період продажів немає."
            );

            y -= 14;

        } else {

            for (var e : byRegion.entrySet()) {

                write(
                        cs,
                        font,
                        8.5f,
                        MARGIN + 8,
                        y,
                        e.getKey()
                                + ": "
                                + money(e.getValue())
                );

                y -= 13;
            }
        }

        // =====================================================
        // Менеджери
        // =====================================================

        y -= 3;

        write(
                cs,
                font,
                9.5f,
                MARGIN,
                y,
                "За менеджерами:"
        );

        y -= 14;

        if (byManager.isEmpty()) {

            write(
                    cs,
                    font,
                    8.5f,
                    MARGIN + 8,
                    y,
                    "Немає даних."
            );

            y -= 14;

        } else {

            for (var e : byManager.entrySet()) {

                write(
                        cs,
                        font,
                        8.5f,
                        MARGIN + 8,
                        y,
                        e.getKey()
                                + ": "
                                + money(e.getValue())
                );

                y -= 13;
            }
        }

        // =====================================================
        // Діаграма
        // =====================================================

        y -= 8;

        drawChart(
                cs,
                font,
                byRegion,
                MARGIN,
                Math.max(120, y)
        );
    }

    // =========================================================
    // Стовпчикова діаграма
    // =========================================================

    private void drawChart(
            PDPageContentStream cs,
            PDFont font,
            Map<String, BigDecimal> values,
            float x,
            float y
    ) throws IOException {

        write(
                cs,
                font,
                10,
                x,
                y,
                "3. Діаграма обсягів продажів за регіонами"
        );

        y -= 18;

        float chartW = 500;
        float chartH = 90;

        cs.moveTo(x, y);
        cs.lineTo(x + chartW, y);
        cs.stroke();

        if (values.isEmpty()) {
            return;
        }

        BigDecimal max =
                values.values()
                        .stream()
                        .max(BigDecimal::compareTo)
                        .orElse(BigDecimal.ONE);

        float slot =
                chartW / values.size();

        int i = 0;

        for (var e : values.entrySet()) {

            float h =
                    max.signum() == 0
                            ? 0
                            : chartH
                            * e.getValue().floatValue()
                            / max.floatValue();

            float bx =
                    x + i * slot + 10;

            float bw =
                    Math.max(25, slot - 20);

            cs.addRect(
                    bx,
                    y,
                    bw,
                    h
            );

            cs.stroke();

            write(
                    cs,
                    font,
                    6.5f,
                    bx,
                    y - 11,
                    truncate(e.getKey(), 12)
            );

            write(
                    cs,
                    font,
                    6.5f,
                    bx,
                    y + h + 4,
                    compactMoney(e.getValue())
            );

            i++;
        }
    }

    // =========================================================
    // Запис тексту
    // =========================================================

    private void write(
            PDPageContentStream cs,
            PDFont font,
            float size,
            float x,
            float y,
            String text
    ) throws IOException {

        cs.beginText();

        cs.setFont(font, size);

        cs.newLineAtOffset(x, y);

        cs.showText(
                text == null ? "" : text
        );

        cs.endText();
    }

    // =========================================================
    // Гроші
    // =========================================================

    private String money(BigDecimal value) {

        return value
                .setScale(
                        2,
                        RoundingMode.HALF_UP
                )
                .toPlainString()
                + " грн";
    }

    private String compactMoney(BigDecimal value) {

        return value
                .setScale(
                        0,
                        RoundingMode.HALF_UP
                )
                .toPlainString();
    }

    // =========================================================
    // Скорочення тексту
    // =========================================================

    private String truncate(
            String text,
            int max
    ) {

        if (text == null) {
            return "";
        }

        return text.length() <= max
                ? text
                : text.substring(
                0,
                Math.max(0, max - 1)
        ) + "…";
    }
}