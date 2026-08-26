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

    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();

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

        return generate(
                from,
                to,
                "Період: " + month
        );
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
                "Період: "
                        + DATE.format(from)
                        + " – "
                        + DATE.format(to);

        return generate(from, to, period);
    }

    // =========================================================
    // Основна генерація PDF
    // =========================================================

    private byte[] generate(
            LocalDate from,
            LocalDate to,
            String periodText
    ) {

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

            // =================================================
            // 1. Сторінки з таблицею
            // =================================================

            int totalTablePages = Math.max(
                    1,
                    (int) Math.ceil(
                            sales.size() / (double) ROWS_PER_PAGE
                    )
            );

            int index = 0;

            for (int pageNo = 0;
                 pageNo < totalTablePages;
                 pageNo++) {

                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);

                try (PDPageContentStream cs =
                             new PDPageContentStream(document, page)) {

                    float y =
                            PAGE_HEIGHT - MARGIN;

                    // -----------------------------------------
                    // Заголовок тільки на першій сторінці
                    // -----------------------------------------

                    if (pageNo == 0) {

                        y = drawTitle(
                                cs,
                                font,
                                bold,
                                periodText,
                                sales,
                                y
                        );

                    } else {

                        write(
                                cs,
                                font,
                                11,
                                MARGIN,
                                y,
                                "ЗВІТ ПРО ПРОДАЖІ — продовження"
                        );

                        y -= 25;
                    }

                    // -----------------------------------------
                    // Заголовок таблиці
                    // -----------------------------------------

                    y = drawTableHeading(
                            cs,
                            font,
                            y
                    );

                    // -----------------------------------------
                    // Рядки таблиці
                    // -----------------------------------------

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
                }
            }

            // =================================================
            // 2. Окрема сторінка з підсумками
            // =================================================

            PDPage summaryPage =
                    new PDPage(PDRectangle.A4);

            document.addPage(summaryPage);

            float summaryY =
                    PAGE_HEIGHT - MARGIN;

            try (PDPageContentStream cs =
                         new PDPageContentStream(
                                 document,
                                 summaryPage
                         )) {

                summaryY = drawSummary(
                        cs,
                        font,
                        sales,
                        summaryY
                );
            }

            // =================================================
            // 3. ОКРЕМА сторінка для діаграми
            // =================================================

            PDPage chartPage =
                    new PDPage(PDRectangle.A4);

            document.addPage(chartPage);

            try (PDPageContentStream cs =
                         new PDPageContentStream(
                                 document,
                                 chartPage
                         )) {

                Map<String, BigDecimal> byRegion =
                        calculateByRegion(sales);

                drawChartPage(
                        cs,
                        font,
                        byRegion
                );
            }

            // =================================================
            // 4. Нумерація сторінок
            // =================================================

            int pages = document.getNumberOfPages();

            for (int i = 0; i < pages; i++) {

                try (PDPageContentStream cs =
                             new PDPageContentStream(
                                     document,
                                     document.getPage(i),
                                     PDPageContentStream.AppendMode.APPEND,
                                     true,
                                     true
                             )) {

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
    // Завантаження шрифту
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
    // Заголовок звіту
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

        y -= 26;

        write(
                cs,
                font,
                11,
                MARGIN,
                y,
                periodText
        );

        y -= 18;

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

        return y - 25;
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
    // Дані одного продажу
    // =========================================================

    private String[] row(Sale sale) {

        return new String[]{
                String.valueOf(sale.id()),
                truncate(sale.product(), 21),
                truncate(sale.region(), 12),
                truncate(sale.manager(), 14),
                money(sale.amount()),
                DATE.format(sale.date())
        };
    }

    // =========================================================
    // Підсумки
    // =========================================================

    private float drawSummary(
            PDPageContentStream cs,
            PDFont font,
            List<Sale> sales,
            float y
    ) throws IOException {

        write(
                cs,
                font,
                15,
                MARGIN,
                y,
                "2. ПІДСУМКИ"
        );

        y -= 32;

        Map<String, BigDecimal> byRegion =
                calculateByRegion(sales);

        Map<String, BigDecimal> byManager =
                calculateByManager(sales);

        // =====================================================
        // Регіони
        // =====================================================

        write(
                cs,
                font,
                11,
                MARGIN,
                y,
                "Продажі за регіонами"
        );

        y -= 22;

        if (byRegion.isEmpty()) {

            write(
                    cs,
                    font,
                    9,
                    MARGIN + 10,
                    y,
                    "За вибраний період продажів немає."
            );

            y -= 20;

        } else {

            for (var entry : byRegion.entrySet()) {

                write(
                        cs,
                        font,
                        9,
                        MARGIN + 10,
                        y,
                        entry.getKey()
                                + ": "
                                + money(entry.getValue())
                );

                y -= 18;
            }
        }

        // =====================================================
        // Менеджери
        // =====================================================

        y -= 15;

        write(
                cs,
                font,
                11,
                MARGIN,
                y,
                "Продажі за менеджерами"
        );

        y -= 22;

        if (byManager.isEmpty()) {

            write(
                    cs,
                    font,
                    9,
                    MARGIN + 10,
                    y,
                    "Немає даних."
            );

        } else {

            for (var entry : byManager.entrySet()) {

                write(
                        cs,
                        font,
                        9,
                        MARGIN + 10,
                        y,
                        entry.getKey()
                                + ": "
                                + money(entry.getValue())
                );

                y -= 18;
            }
        }

        return y;
    }

    // =========================================================
    // Сторінка діаграми
    // =========================================================

    private void drawChartPage(
            PDPageContentStream cs,
            PDFont font,
            Map<String, BigDecimal> values
    ) throws IOException {

        float titleY =
                PAGE_HEIGHT - MARGIN;

        write(
                cs,
                font,
                15,
                MARGIN,
                titleY,
                "3. ДІАГРАМА ОБСЯГІВ ПРОДАЖІВ ЗА РЕГІОНАМИ"
        );

        float chartX = MARGIN;
        float chartY = 250;

        float chartW = PAGE_WIDTH - (MARGIN * 2);
        float chartH = 350;

        // -----------------------------------------------------
        // Вертикальна вісь
        // -----------------------------------------------------

        cs.moveTo(chartX, chartY);
        cs.lineTo(chartX, chartY + chartH);
        cs.stroke();

        // -----------------------------------------------------
        // Горизонтальна вісь
        // -----------------------------------------------------

        cs.moveTo(chartX, chartY);
        cs.lineTo(chartX + chartW, chartY);
        cs.stroke();

        if (values.isEmpty()) {

            write(
                    cs,
                    font,
                    10,
                    chartX + 20,
                    chartY + chartH / 2,
                    "За вибраний період продажів немає."
            );

            return;
        }

        BigDecimal max =
                values.values()
                        .stream()
                        .max(BigDecimal::compareTo)
                        .orElse(BigDecimal.ONE);

        if (max.signum() == 0) {
            max = BigDecimal.ONE;
        }

        int count = values.size();

        float slot =
                chartW / count;

        float barWidth =
                Math.min(
                        80,
                        slot * 0.55f
                );

        int index = 0;

        for (var entry : values.entrySet()) {

            float value =
                    entry.getValue().floatValue();

            float barHeight =
                    chartH * value / max.floatValue();

            float center =
                    chartX
                            + slot * index
                            + slot / 2;

            float barX =
                    center - barWidth / 2;

            // -------------------------------------------------
            // Стовпчик
            // -------------------------------------------------

            cs.addRect(
                    barX,
                    chartY,
                    barWidth,
                    Math.max(1, barHeight)
            );

            cs.fill();

            // -------------------------------------------------
            // Значення
            // -------------------------------------------------

            String valueText =
                    compactMoney(entry.getValue());

            float valueWidth =
                    getTextWidth(
                            font,
                            8,
                            valueText
                    );

            write(
                    cs,
                    font,
                    8,
                    center - valueWidth / 2,
                    chartY + barHeight + 10,
                    valueText
            );

            // -------------------------------------------------
            // Назва регіону
            // -------------------------------------------------

            String region =
                    truncate(
                            entry.getKey(),
                            14
                    );

            float regionWidth =
                    getTextWidth(
                            font,
                            8,
                            region
                    );

            write(
                    cs,
                    font,
                    8,
                    center - regionWidth / 2,
                    chartY - 18,
                    region
            );

            index++;
        }
    }

    // =========================================================
    // Розрахунок по регіонах
    // =========================================================

    private Map<String, BigDecimal> calculateByRegion(
            List<Sale> sales
    ) {

        Map<String, BigDecimal> result =
                new LinkedHashMap<>();

        for (Sale sale : sales) {

            result.merge(
                    sale.region(),
                    sale.amount(),
                    BigDecimal::add
            );
        }

        return result;
    }

    // =========================================================
    // Розрахунок по менеджерах
    // =========================================================

    private Map<String, BigDecimal> calculateByManager(
            List<Sale> sales
    ) {

        Map<String, BigDecimal> result =
                new LinkedHashMap<>();

        for (Sale sale : sales) {

            result.merge(
                    sale.manager(),
                    sale.amount(),
                    BigDecimal::add
            );
        }

        return result;
    }

    // =========================================================
    // Виведення тексту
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
    // Ширина тексту
    // =========================================================

    private float getTextWidth(
            PDFont font,
            float fontSize,
            String text
    ) throws IOException {

        if (text == null || text.isEmpty()) {
            return 0;
        }

        return font.getStringWidth(text)
                / 1000f
                * fontSize;
    }

    // =========================================================
    // Формат грошей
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

        if (text.length() <= max) {
            return text;
        }

        return text.substring(
                0,
                Math.max(0, max - 1)
        )
                + "…";
    }
}