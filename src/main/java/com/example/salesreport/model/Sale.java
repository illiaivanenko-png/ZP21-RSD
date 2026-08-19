package com.example.salesreport.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Sale(
        Long id,
        String product,
        String region,
        String manager,
        BigDecimal amount,
        LocalDate date
) {}
