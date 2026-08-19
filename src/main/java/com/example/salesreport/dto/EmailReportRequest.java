package com.example.salesreport.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.YearMonth;
import java.util.List;

public record EmailReportRequest(
        @NotNull(message = "month is required") YearMonth month,
        @NotEmpty(message = "recipients must contain at least one email") List<@Email(message = "invalid email") String> recipients
) {}
