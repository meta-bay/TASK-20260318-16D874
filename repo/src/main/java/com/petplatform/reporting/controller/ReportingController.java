package com.petplatform.reporting.controller;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import com.petplatform.reporting.dto.ReportingDtos.IndicatorResponse;
import com.petplatform.reporting.dto.ReportingDtos.MetricResponse;
import com.petplatform.reporting.dto.ReportingDtos.SaveIndicatorRequest;
import com.petplatform.reporting.dto.ReportingDtos.SaveReportRequest;
import com.petplatform.reporting.dto.ReportingDtos.SavedReportResponse;
import com.petplatform.reporting.service.ReportingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/indicators")
    public ApiResponse<List<IndicatorResponse>> indicators() {
        return ApiResponse.success(reportingService.listIndicators());
    }

    @PostMapping("/indicators")
    public ResponseEntity<ApiResponse<IndicatorResponse>> createIndicator(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                          @Valid @RequestBody SaveIndicatorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Indicator created", reportingService.createIndicator(principal, request)));
    }

    @GetMapping("/metrics")
    public ApiResponse<List<MetricResponse>> metrics(@RequestParam(required = false) Long indicatorId) {
        return ApiResponse.success(reportingService.metrics(indicatorId));
    }

    @GetMapping("/saved")
    public ApiResponse<List<SavedReportResponse>> saved(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return ApiResponse.success(reportingService.listSaved(principal));
    }

    @PostMapping("/saved")
    public ResponseEntity<ApiResponse<SavedReportResponse>> save(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                 @Valid @RequestBody SaveReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Saved report created", reportingService.saveReport(principal, request)));
    }

    @GetMapping("/saved/{id}/run")
    public ApiResponse<SavedReportResponse> run(@AuthenticationPrincipal AuthUserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(reportingService.getSaved(principal, id));
    }
}
