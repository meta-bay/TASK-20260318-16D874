package com.petplatform.reporting.service;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.reporting.domain.IndicatorDefinition;
import com.petplatform.reporting.domain.ReportMetric;
import com.petplatform.reporting.domain.SavedReport;
import com.petplatform.reporting.dto.ReportingDtos.IndicatorResponse;
import com.petplatform.reporting.dto.ReportingDtos.MetricResponse;
import com.petplatform.reporting.dto.ReportingDtos.SaveIndicatorRequest;
import com.petplatform.reporting.dto.ReportingDtos.SaveReportRequest;
import com.petplatform.reporting.dto.ReportingDtos.SavedReportResponse;
import com.petplatform.reporting.repository.IndicatorDefinitionRepository;
import com.petplatform.reporting.repository.ReportMetricRepository;
import com.petplatform.reporting.repository.SavedReportRepository;
import com.petplatform.user.domain.UserRole;
import com.petplatform.auth.repository.UserAccountRepository;
import com.petplatform.product.repository.SpuRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportingService {

    private final IndicatorDefinitionRepository indicatorRepository;
    private final ReportMetricRepository metricRepository;
    private final SavedReportRepository savedReportRepository;
    private final UserAccountRepository userAccountRepository;
    private final SpuRepository spuRepository;

    public ReportingService(IndicatorDefinitionRepository indicatorRepository,
                            ReportMetricRepository metricRepository,
                            SavedReportRepository savedReportRepository,
                            UserAccountRepository userAccountRepository,
                            SpuRepository spuRepository) {
        this.indicatorRepository = indicatorRepository;
        this.metricRepository = metricRepository;
        this.savedReportRepository = savedReportRepository;
        this.userAccountRepository = userAccountRepository;
        this.spuRepository = spuRepository;
    }

    @Transactional
    public void aggregateDailyMetrics() {
        String today = LocalDate.now().toString();
        
        indicatorRepository.findByNameIgnoreCase("Total Users").ifPresent(indicator -> {
            long count = userAccountRepository.count();
            ReportMetric m = new ReportMetric();
            m.setIndicatorId(indicator.getId());
            m.setTimeDimension(today);
            m.setValue(BigDecimal.valueOf(count));
            metricRepository.save(m);
        });

        indicatorRepository.findByNameIgnoreCase("Total Products").ifPresent(indicator -> {
            long count = spuRepository.count();
            ReportMetric m = new ReportMetric();
            m.setIndicatorId(indicator.getId());
            m.setTimeDimension(today);
            m.setValue(BigDecimal.valueOf(count));
            metricRepository.save(m);
        });
    }

    @Transactional
    public IndicatorResponse createIndicator(AuthUserPrincipal principal, SaveIndicatorRequest request) {
        if (UserRole.parse(principal.getRoleCode()) != UserRole.ADMIN) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (indicatorRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Indicator already exists");
        }
        IndicatorDefinition i = new IndicatorDefinition();
        i.setName(request.name().trim());
        i.setDescription(request.description());
        i.setFormula(request.formula());
        i.setUnit(request.unit());
        i.setCreatedBy(principal.getUserId());
        return map(indicatorRepository.save(i));
    }

    @Transactional(readOnly = true)
    public List<IndicatorResponse> listIndicators() {
        return indicatorRepository.findAll().stream().map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public List<MetricResponse> metrics(Long indicatorId) {
        List<ReportMetric> metrics = indicatorId == null ? metricRepository.findAll() : metricRepository.findByIndicatorId(indicatorId);
        return metrics.stream().map(this::mapMetric).toList();
    }

    @Transactional
    public SavedReportResponse saveReport(AuthUserPrincipal principal, SaveReportRequest request) {
        SavedReport report = new SavedReport();
        report.setCreatorId(principal.getUserId());
        report.setName(request.name().trim());
        report.setFilterConfig(request.filterConfig());
        return mapSaved(savedReportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public List<SavedReportResponse> listSaved(AuthUserPrincipal principal) {
        return savedReportRepository.findByCreatorId(principal.getUserId()).stream().map(this::mapSaved).toList();
    }

    @Transactional(readOnly = true)
    public SavedReportResponse getSaved(AuthUserPrincipal principal, Long id) {
        SavedReport report = savedReportRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Saved report not found"));
        if (!report.getCreatorId().equals(principal.getUserId())
            && UserRole.parse(principal.getRoleCode()) != UserRole.ADMIN
            && UserRole.parse(principal.getRoleCode()) != UserRole.REVIEWER) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return mapSaved(report);
    }

    private IndicatorResponse map(IndicatorDefinition i) {
        return new IndicatorResponse(i.getId(), i.getName(), i.getDescription(), i.getFormula(), i.getUnit(), i.getCreatedBy(), i.getCreatedAt());
    }

    private MetricResponse mapMetric(ReportMetric m) {
        return new MetricResponse(m.getId(), m.getIndicatorId(), m.getOrgDimension(), m.getTimeDimension(), m.getBusinessDimension(), m.getValue(), m.getAggregatedAt());
    }

    private SavedReportResponse mapSaved(SavedReport s) {
        return new SavedReportResponse(s.getId(), s.getName(), s.getFilterConfig(), s.getCreatedAt());
    }
}
