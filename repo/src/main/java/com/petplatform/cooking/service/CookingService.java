package com.petplatform.cooking.service;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.cooking.domain.CookingProcess;
import com.petplatform.cooking.domain.ProcessExecution;
import com.petplatform.cooking.domain.TechniqueCard;
import com.petplatform.cooking.dto.CookingDtos.CheckpointRequest;
import com.petplatform.cooking.dto.CookingDtos.CreateProcessRequest;
import com.petplatform.cooking.dto.CookingDtos.CreateTechniqueCardRequest;
import com.petplatform.cooking.dto.CookingDtos.ExecutionResponse;
import com.petplatform.cooking.dto.CookingDtos.ProcessResponse;
import com.petplatform.cooking.dto.CookingDtos.StartExecutionRequest;
import com.petplatform.cooking.dto.CookingDtos.TechniqueCardResponse;
import com.petplatform.cooking.repository.CookingProcessRepository;
import com.petplatform.cooking.repository.ProcessExecutionRepository;
import com.petplatform.cooking.repository.TechniqueCardRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CookingService {

    private final CookingProcessRepository processRepository;
    private final ProcessExecutionRepository executionRepository;
    private final TechniqueCardRepository techniqueCardRepository;

    public CookingService(CookingProcessRepository processRepository,
                          ProcessExecutionRepository executionRepository,
                          TechniqueCardRepository techniqueCardRepository) {
        this.processRepository = processRepository;
        this.executionRepository = executionRepository;
        this.techniqueCardRepository = techniqueCardRepository;
    }

    @Transactional
    public ProcessResponse createProcess(AuthUserPrincipal principal, CreateProcessRequest request) {
        CookingProcess process = new CookingProcess();
        process.setCreatorId(principal.getUserId());
        process.setTitle(request.title().trim());
        process.setDescription(request.description());
        return toProcessResponse(processRepository.save(process));
    }

    @Transactional(readOnly = true)
    public List<ProcessResponse> listProcesses() {
        return processRepository.findAll().stream().map(this::toProcessResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProcessResponse getProcess(Long id) {
        return toProcessResponse(processRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Process not found")));
    }

    @Transactional
    public ExecutionResponse startExecution(AuthUserPrincipal principal, StartExecutionRequest request) {
        processRepository.findById(request.processId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Process not found"));
        ProcessExecution e = new ProcessExecution();
        e.setProcessId(request.processId());
        e.setUserId(principal.getUserId());
        return toExecution(executionRepository.save(e));
    }

    @Transactional
    public ExecutionResponse checkpoint(AuthUserPrincipal principal, Long id, CheckpointRequest request) {
        ProcessExecution e = executionRepository.findByIdAndUserId(id, principal.getUserId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied"));
        e.setCurrentStepOrder(request.currentStepOrder());
        e.setCheckpointData(request.checkpointData());
        e.setLastCheckpointAt(Instant.now());
        return toExecution(executionRepository.save(e));
    }

    @Transactional
    public ExecutionResponse complete(AuthUserPrincipal principal, Long id) {
        ProcessExecution e = executionRepository.findByIdAndUserId(id, principal.getUserId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied"));
        e.setStatus("COMPLETED");
        e.setCompletedAt(Instant.now());
        return toExecution(executionRepository.save(e));
    }

    @Transactional(readOnly = true)
    public ExecutionResponse getExecution(AuthUserPrincipal principal, Long id) {
        ProcessExecution e = executionRepository.findByIdAndUserId(id, principal.getUserId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied"));
        return toExecution(e);
    }

    @Transactional
    public TechniqueCardResponse createTechniqueCard(AuthUserPrincipal principal, CreateTechniqueCardRequest request) {
        TechniqueCard card = new TechniqueCard();
        card.setTitle(request.title().trim());
        card.setBody(request.body().trim());
        card.setTags(request.tags() == null ? null : String.join(",", request.tags()));
        card.setCreatorId(principal.getUserId());
        return toCard(techniqueCardRepository.save(card));
    }

    @Transactional(readOnly = true)
    public List<TechniqueCardResponse> listTechniqueCards(String tag) {
        List<TechniqueCard> cards = tag == null || tag.isBlank()
            ? techniqueCardRepository.findAll()
            : techniqueCardRepository.findByTagsContainingIgnoreCase(tag.trim());
        return cards.stream().map(this::toCard).toList();
    }

    private ProcessResponse toProcessResponse(CookingProcess p) {
        return new ProcessResponse(p.getId(), p.getTitle(), p.getDescription(), p.getCreatorId(), p.getCreatedAt());
    }

    private ExecutionResponse toExecution(ProcessExecution e) {
        return new ExecutionResponse(e.getId(), e.getProcessId(), e.getUserId(), e.getStatus(), e.getCurrentStepOrder(), e.getCheckpointData(), e.getLastCheckpointAt(), e.getStartedAt(), e.getCompletedAt());
    }

    private TechniqueCardResponse toCard(TechniqueCard c) {
        return new TechniqueCardResponse(c.getId(), c.getTitle(), c.getBody(), c.getTags(), c.getCreatorId(), c.getCreatedAt());
    }
}
