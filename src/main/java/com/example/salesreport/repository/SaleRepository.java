package com.example.salesreport.repository;

import com.example.salesreport.model.Sale;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class SaleRepository {
    private final AtomicLong sequence = new AtomicLong(0);
    private final List<Sale> sales = new ArrayList<>();

    public SaleRepository() {
        seed("Ноутбук Lenovo", "Центр", "Іваненко", "42000.00", "2025-01-10");
        seed("Монітор Dell", "Північ", "Петренко", "18500.00", "2025-01-12");
        seed("Клавіатура Logitech", "Центр", "Іваненко", "3200.00", "2025-01-15");
        seed("Принтер HP", "Південь", "Сидоренко", "12900.00", "2025-01-18");
        seed("Миша Logitech", "Північ", "Петренко", "1800.00", "2025-01-22");
        seed("Ноутбук ASUS", "Захід", "Коваленко", "51500.00", "2025-02-03");
        seed("Монітор LG", "Центр", "Іваненко", "16300.00", "2025-02-11");
        seed("МФУ Canon", "Захід", "Коваленко", "27800.00", "2025-02-17");
        seed("Сканер Epson", "Південь", "Сидоренко", "9400.00", "2025-03-04");
        seed("Ноутбук HP", "Північ", "Петренко", "38900.00", "2025-03-09");
        seed("SSD Samsung", "Центр", "Іваненко", "6200.00", "2025-03-21");
        seed("Проєктор Epson", "Захід", "Коваленко", "24100.00", "2025-03-27");
    }

    private void seed(String product, String region, String manager, String amount, String date) {
        save(new Sale(sequence.incrementAndGet(), product, region, manager, new BigDecimal(amount), LocalDate.parse(date)));
    }

    public synchronized Sale save(Sale sale) {
        sales.add(sale);
        return sale;
    }

    public synchronized long nextId() {
        return sequence.incrementAndGet();
    }

    public synchronized List<Sale> findAll() {
        return sales.stream().sorted(Comparator.comparing(Sale::date).thenComparing(Sale::id)).toList();
    }

    public synchronized List<Sale> findByFilter(String region, String manager) {
        return sales.stream()
                .filter(s -> region == null || region.isBlank() || s.region().equalsIgnoreCase(region))
                .filter(s -> manager == null || manager.isBlank() || s.manager().equalsIgnoreCase(manager))
                .sorted(Comparator.comparing(Sale::date).thenComparing(Sale::id))
                .toList();
    }
}
