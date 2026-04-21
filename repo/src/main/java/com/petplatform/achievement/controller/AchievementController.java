package com.petplatform.achievement.controller;

import com.petplatform.achievement.dto.AchievementDtos.AchievementDetailResponse;
import com.petplatform.achievement.dto.AchievementDtos.AchievementResponse;
import com.petplatform.achievement.dto.AchievementDtos.AttachmentResponse;
import com.petplatform.achievement.dto.AchievementDtos.CreateAchievementRequest;
import com.petplatform.achievement.dto.AchievementDtos.ReviewRequest;
import com.petplatform.achievement.service.AchievementService;
import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
    public ApiResponse<List<AchievementResponse>> list(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return ApiResponse.success(achievementService.list(principal));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AchievementResponse>> create(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                   @Valid @RequestBody CreateAchievementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Achievement created", achievementService.create(principal, request)));
    }

    @GetMapping("/{id}")
    public ApiResponse<AchievementDetailResponse> detail(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                         @PathVariable Long id) {
        return ApiResponse.success(achievementService.detail(principal, id));
    }

    @PutMapping("/{id}/review")
    public ApiResponse<AchievementResponse> review(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                   @PathVariable Long id,
                                                   @Valid @RequestBody ReviewRequest request) {
        return ApiResponse.success(achievementService.review(principal, id, request));
    }

    @PostMapping("/{id}/attachments")
    public ResponseEntity<ApiResponse<AttachmentResponse>> upload(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                  @PathVariable Long id,
                                                                  @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Attachment uploaded", achievementService.upload(principal, id, file)));
    }
}
