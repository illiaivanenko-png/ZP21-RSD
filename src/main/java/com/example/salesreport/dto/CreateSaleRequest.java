package com.example.salesreport.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateSaleRequest(
        @NotBlank(message = "product is required") String product,
        @NotBlank(message = "region is required") String region,
        @NotBlank(message = "manager is required") String manager,
        @NotNull(message = "amount is required") @DecimalMin(value = "0.01", message = "amount must be greater than 0") BigDecimal amount,
        @NotNull(message = "date is required") @PastOrPresent(message = "date cannot be in the future") LocalDate date
) {}
