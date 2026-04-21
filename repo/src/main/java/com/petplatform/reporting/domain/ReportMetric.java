package com.petplatform.reporting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "report_metrics")
public class ReportMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "indicator_id", nullable = false)
    private Long indicatorId;

    @Column(name = "org_dimension", length = 128)
    private String orgDimension;

    @Column(name = "time_dimension", nullable = false, length = 32)
    private String timeDimension;

    @Column(name = "business_dimension", length = 128)
    private String businessDimension;

    @Column(name = "metric_value", nullable = false, precision = 18, scale = 4)
    private BigDecimal value;

    @Column(name = "aggregated_at", nullable = false)
    private Instant aggregatedAt;

    @PrePersist
    public void onCreate() {
        this.aggregatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getIndicatorId() { return indicatorId; }
    public void setIndicatorId(Long indicatorId) { this.indicatorId = indicatorId; }
    public String getOrgDimension() { return orgDimension; }
    public void setOrgDimension(String orgDimension) { this.orgDimension = orgDimension; }
    public String getTimeDimension() { return timeDimension; }
    public void setTimeDimension(String timeDimension) { this.timeDimension = timeDimension; }
    public String getBusinessDimension() { return businessDimension; }
    public void setBusinessDimension(String businessDimension) { this.businessDimension = businessDimension; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }
    public Instant getAggregatedAt() { return aggregatedAt; }
}
