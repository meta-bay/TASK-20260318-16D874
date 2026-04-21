package com.petplatform.achievement.service;

import com.petplatform.achievement.domain.AchievementReport;
import com.petplatform.achievement.domain.AttachmentVersion;
import com.petplatform.achievement.dto.AchievementDtos.AchievementDetailResponse;
import com.petplatform.achievement.dto.AchievementDtos.AchievementResponse;
import com.petplatform.achievement.dto.AchievementDtos.AttachmentResponse;
import com.petplatform.achievement.dto.AchievementDtos.CreateAchievementRequest;
import com.petplatform.achievement.dto.AchievementDtos.ReviewRequest;
import com.petplatform.achievement.repository.AchievementReportRepository;
import com.petplatform.achievement.repository.AttachmentVersionRepository;
import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.user.domain.UserRole;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AchievementService {

    private static final Logger log = LoggerFactory.getLogger(AchievementService.class);

    private final AchievementReportRepository reportRepository;
    private final AttachmentVersionRepository attachmentRepository;
    private final Path baseDir;

    public AchievementService(AchievementReportRepository reportRepository,
                              AttachmentVersionRepository attachmentRepository,
                              @Value("${FILE_STORAGE_DIR:/tmp/pet-platform-files}") String fileStorageDir) {
        this.reportRepository = reportRepository;
        this.attachmentRepository = attachmentRepository;
        this.baseDir = Path.of(fileStorageDir, "achievements");
    }

    @Transactional
    public AchievementResponse create(AuthUserPrincipal principal, CreateAchievementRequest request) {
        log.info("Creating achievement report: {} by user: {}", request.title(), principal.getUsername());
        AchievementReport report = new AchievementReport();
        report.setTitle(request.title().trim());
        report.setPeriod(request.period().trim());
        report.setResponsiblePerson(request.responsiblePerson().trim());
        report.setConclusion(request.conclusion().trim());
        report.setSubmitterId(principal.getUserId());
        AchievementReport saved = reportRepository.save(report);
        log.info("Achievement report created with ID: {}", saved.getId());
        return map(saved);
    }

    @Transactional(readOnly = true)
    public List<AchievementResponse> list(AuthUserPrincipal principal) {
        log.info("Listing achievement reports for user: {}", principal.getUsername());
        if (UserRole.parse(principal.getRoleCode()) == UserRole.REVIEWER || UserRole.parse(principal.getRoleCode()) == UserRole.ADMIN) {
            return reportRepository.findAll().stream().map(this::map).toList();
        }
        return reportRepository.findBySubmitterId(principal.getUserId()).stream().map(this::map).toList();
    }

    @Transactional(readOnly = true)
    public AchievementDetailResponse detail(AuthUserPrincipal principal, Long id) {
        log.info("Fetching achievement detail for ID: {} by user: {}", id, principal.getUsername());
        AchievementReport report = reportRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Achievement not found"));
        
        checkAccess(principal, report);
        
        List<AttachmentResponse> attachments = attachmentRepository.findByAchievementIdOrderByVersionAsc(id).stream().map(this::mapAttachment).toList();
        return new AchievementDetailResponse(map(report), attachments);
    }

    @Transactional
    public AchievementResponse review(AuthUserPrincipal principal, Long id, ReviewRequest request) {
        log.info("Reviewing achievement report ID: {} by user: {}, status: {}", id, principal.getUsername(), request.status());
        UserRole role = UserRole.parse(principal.getRoleCode());
        if (role != UserRole.ADMIN && role != UserRole.REVIEWER) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
        String status = request.status().trim().toUpperCase();
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Invalid review status");
        }
        AchievementReport report = reportRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Achievement not found"));
        report.setStatus(status);
        report.setReviewerId(principal.getUserId());
        report.setReviewedAt(Instant.now());
        AchievementReport saved = reportRepository.save(report);
        log.info("Achievement report ID: {} reviewed", saved.getId());
        return map(saved);
    }

    @Transactional
    public AttachmentResponse upload(AuthUserPrincipal principal, Long id, MultipartFile file) {
        log.info("Uploading attachment for achievement report ID: {} by user: {}", id, principal.getUsername());
        AchievementReport report = reportRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Achievement not found"));
        
        checkAccess(principal, report);

        List<AttachmentVersion> versions = attachmentRepository.findByAchievementIdOrderByVersionAsc(id);
        int nextVersion = versions.isEmpty() ? 1 : versions.get(versions.size() - 1).getVersion() + 1;
        try {
            Files.createDirectories(baseDir);
            Path target = baseDir.resolve(id + "_v" + nextVersion + "_" + file.getOriginalFilename());
            file.transferTo(target);

            AttachmentVersion av = new AttachmentVersion();
            av.setAchievementId(report.getId());
            av.setVersion(nextVersion);
            av.setFilename(file.getOriginalFilename());
            av.setFilePath(target.toString());
            av.setFileSize(file.getSize());
            av.setMimeType(file.getContentType() == null ? "application/octet-stream" : file.getContentType());
            av.setUploadedBy(principal.getUserId());
            AttachmentVersion saved = attachmentRepository.save(av);
            log.info("Attachment uploaded for report ID: {}, version: {}", id, nextVersion);
            return mapAttachment(saved);
        } catch (IOException ex) {
            log.error("Attachment upload failed for report ID: {}", id, ex);
            throw new ApiBusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Attachment upload failed");
        }
    }

    private void checkAccess(AuthUserPrincipal principal, AchievementReport report) {
        UserRole role = UserRole.parse(principal.getRoleCode());
        if (role == UserRole.ADMIN || role == UserRole.REVIEWER) {
            return;
        }
        if (!report.getSubmitterId().equals(principal.getUserId())) {
            log.warn("Access denied for achievement report ID: {} for user: {}", report.getId(), principal.getUsername());
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private AchievementResponse map(AchievementReport report) {
        return new AchievementResponse(report.getId(), report.getTitle(), report.getPeriod(), report.getResponsiblePerson(), report.getConclusion(), report.getStatus(), report.getSubmitterId(), report.getReviewerId(), report.getReviewedAt(), report.getCreatedAt());
    }

    private AttachmentResponse mapAttachment(AttachmentVersion a) {
        return new AttachmentResponse(a.getId(), a.getVersion(), a.getFilename(), a.getFileSize(), a.getMimeType(), a.getUploadedAt());
    }
}
