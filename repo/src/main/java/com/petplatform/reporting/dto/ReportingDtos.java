package com.petplatform.reporting.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class ReportingDtos {

    public record SaveIndicatorRequest(@NotBlank(message = "name is required") String name, String description, String formula, String unit) {}
    public record IndicatorResponse(Long id, String name, String description, String formula, String unit, Long createdBy, Instant createdAt) {}

    public record MetricResponse(Long id, Long indicatorId, String orgDimension, String timeDimension, String businessDimension, BigDecimal value, Instant aggregatedAt) {}

    public record SaveReportRequest(@NotBlank(message = "name is required") String name, @NotBlank(message = "filterConfig is required") String filterConfig) {}
    public record SavedReportResponse(Long id, String name, String filterConfig, Instant createdAt) {}
}
