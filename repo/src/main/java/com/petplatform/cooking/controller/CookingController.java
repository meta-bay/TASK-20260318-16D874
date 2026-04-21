package com.petplatform.cooking.controller;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import com.petplatform.cooking.dto.CookingDtos.CheckpointRequest;
import com.petplatform.cooking.dto.CookingDtos.CreateProcessRequest;
import com.petplatform.cooking.dto.CookingDtos.CreateTechniqueCardRequest;
import com.petplatform.cooking.dto.CookingDtos.ExecutionResponse;
import com.petplatform.cooking.dto.CookingDtos.ProcessResponse;
import com.petplatform.cooking.dto.CookingDtos.StartExecutionRequest;
import com.petplatform.cooking.dto.CookingDtos.TechniqueCardResponse;
import com.petplatform.cooking.service.CookingService;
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

@RestController
@RequestMapping("/api/cooking")
public class CookingController {

    private final CookingService cookingService;

    public CookingController(CookingService cookingService) {
        this.cookingService = cookingService;
    }

    @GetMapping("/processes")
    public ApiResponse<List<ProcessResponse>> listProcesses() {
        return ApiResponse.success(cookingService.listProcesses());
    }

    @PostMapping("/processes")
    public ResponseEntity<ApiResponse<ProcessResponse>> createProcess(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                      @Valid @RequestBody CreateProcessRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Process created", cookingService.createProcess(principal, request)));
    }

    @GetMapping("/processes/{id}")
    public ApiResponse<ProcessResponse> getProcess(@PathVariable Long id) {
        return ApiResponse.success(cookingService.getProcess(id));
    }

    @PostMapping("/executions")
    public ResponseEntity<ApiResponse<ExecutionResponse>> start(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                @Valid @RequestBody StartExecutionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Execution started", cookingService.startExecution(principal, request)));
    }

    @PutMapping("/executions/{id}/checkpoint")
    public ApiResponse<ExecutionResponse> checkpoint(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                     @PathVariable Long id,
                                                     @Valid @RequestBody CheckpointRequest request) {
        return ApiResponse.success(cookingService.checkpoint(principal, id, request));
    }

    @PutMapping("/executions/{id}/complete")
    public ApiResponse<ExecutionResponse> complete(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                   @PathVariable Long id) {
        return ApiResponse.success(cookingService.complete(principal, id));
    }

    @GetMapping("/executions/{id}")
    public ApiResponse<ExecutionResponse> execution(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                    @PathVariable Long id) {
        return ApiResponse.success(cookingService.getExecution(principal, id));
    }

    @GetMapping("/technique-cards")
    public ApiResponse<List<TechniqueCardResponse>> cards(@RequestParam(required = false) String tag) {
        return ApiResponse.success(cookingService.listTechniqueCards(tag));
    }

    @PostMapping("/technique-cards")
    public ResponseEntity<ApiResponse<TechniqueCardResponse>> createCard(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                         @Valid @RequestBody CreateTechniqueCardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Technique card created", cookingService.createTechniqueCard(principal, request)));
    }
}
