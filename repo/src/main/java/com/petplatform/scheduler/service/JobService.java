package com.petplatform.scheduler.service;

import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.security.service.AuditLogService;
import com.petplatform.messaging.service.MessagingService;
import com.petplatform.reporting.service.ReportingService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class JobService {

    private final Set<String> runningJobs = ConcurrentHashMap.newKeySet();
    private final AuditLogService auditLogService;
    private final MessagingService messagingService;
    private final ReportingService reportingService;
    private final Path fileStorageDir;
    private final Path backupDir;

    public JobService(AuditLogService auditLogService,
                      MessagingService messagingService,
                      ReportingService reportingService,
                      @Value("${FILE_STORAGE_DIR:/tmp/pet-platform-files}") String fileStorageDir,
                      @Value("${BACKUP_DIR:/tmp/pet-platform-backups}") String backupDir) {
        this.auditLogService = auditLogService;
        this.messagingService = messagingService;
        this.reportingService = reportingService;
        this.fileStorageDir = Path.of(fileStorageDir);
        this.backupDir = Path.of(backupDir);
    }

    public void trigger(String jobName) {
        if (!Set.of("report-aggregation", "message-cleanup", "backup-full", "backup-incremental").contains(jobName)) {
            throw new ApiBusinessException(HttpStatus.NOT_FOUND, "Unknown job name");
        }
        if (!runningJobs.add(jobName)) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Job is already running");
        }
        try {
            execute(jobName);
            auditLogService.log(null, "job.trigger", "scheduler", jobName, "{\"status\":\"success\"}");
        } catch (Exception ex) {
            auditLogService.log(null, "job.trigger", "scheduler", jobName, "{\"status\":\"failed\",\"error\":\"" + ex.getMessage() + "\"}");
            throw ex;
        } finally {
            runningJobs.remove(jobName);
        }
    }

    private void execute(String jobName) {
        switch (jobName) {
            case "report-aggregation" -> reportingService.aggregateDailyMetrics();
            case "message-cleanup" -> messagingService.deleteMessagesOlderThan(180);
            case "backup-full", "backup-incremental" -> executeBackup(jobName.contains("full"));
        }
    }

    private void executeBackup(boolean full) {
        try {
            Files.createDirectories(backupDir);
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String filename = (full ? "full_" : "inc_") + timestamp + ".bak";
            // In a real system, we would zip fileStorageDir and dump DB.
            // Here we just touch a marker file to represent success.
            Files.writeString(backupDir.resolve(filename), "Mock backup of " + fileStorageDir);
        } catch (IOException ex) {
            throw new RuntimeException("Backup failed", ex);
        }
    }

    @Scheduled(cron = "0 0 2 * * *")
    public void nightlyReportAggregation() {
        trigger("report-aggregation");
    }

    @Scheduled(cron = "0 0 * * * *")
    public void hourlyIncrementalBackup() {
        trigger("backup-incremental");
    }
}
