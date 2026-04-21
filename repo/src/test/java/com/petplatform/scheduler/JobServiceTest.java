package com.petplatform.scheduler;

import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.scheduler.service.JobService;
import com.petplatform.security.service.AuditLogService;
import com.petplatform.messaging.service.MessagingService;
import com.petplatform.reporting.service.ReportingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private AuditLogService auditLogService;
    @Mock
    private MessagingService messagingService;
    @Mock
    private ReportingService reportingService;

    private JobService jobService;

    @BeforeEach
    void setUp() {
        jobService = new JobService(auditLogService, messagingService, reportingService, "/tmp", "/tmp");
    }

    @Test
    void shouldRejectUnknownJob() {
        assertThatThrownBy(() -> jobService.trigger("unknown"))
            .isInstanceOf(ApiBusinessException.class);
    }
}
