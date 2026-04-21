package com.petplatform.messaging.service;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.messaging.domain.ImSession;
import com.petplatform.messaging.domain.ImSessionParticipant;
import com.petplatform.messaging.domain.Message;
import com.petplatform.messaging.domain.MessageStatus;
import com.petplatform.messaging.dto.MessagingDtos.CreateSessionRequest;
import com.petplatform.messaging.dto.MessagingDtos.MessageListResponse;
import com.petplatform.messaging.dto.MessagingDtos.MessageResponse;
import com.petplatform.messaging.dto.MessagingDtos.SendMessageRequest;
import com.petplatform.messaging.dto.MessagingDtos.SessionListResponse;
import com.petplatform.messaging.dto.MessagingDtos.SessionResponse;
import com.petplatform.messaging.repository.ImSessionParticipantRepository;
import com.petplatform.messaging.repository.ImSessionRepository;
import com.petplatform.messaging.repository.MessageRepository;
import com.petplatform.messaging.repository.MessageStatusRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessagingService {

    private final ImSessionRepository imSessionRepository;
    private final ImSessionParticipantRepository participantRepository;
    private final MessageRepository messageRepository;
    private final MessageStatusRepository statusRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public MessagingService(ImSessionRepository imSessionRepository,
                            ImSessionParticipantRepository participantRepository,
                            MessageRepository messageRepository,
                            MessageStatusRepository statusRepository,
                            SimpMessagingTemplate messagingTemplate) {
        this.imSessionRepository = imSessionRepository;
        this.participantRepository = participantRepository;
        this.messageRepository = messageRepository;
        this.statusRepository = statusRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public SessionResponse createSession(AuthUserPrincipal principal, CreateSessionRequest request) {
        Set<Long> participants = new HashSet<>(request.participantIds());
        participants.add(principal.getUserId());
        if ("ONE_ON_ONE".equalsIgnoreCase(request.type()) && participants.size() != 2) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "ONE_ON_ONE requires exactly one other participant");
        }

        ImSession session = new ImSession();
        session.setType(request.type().trim().toUpperCase());
        session.setCreatorId(principal.getUserId());
        ImSession saved = imSessionRepository.save(session);

        for (Long userId : participants) {
            ImSessionParticipant p = new ImSessionParticipant();
            p.setSessionId(saved.getId());
            p.setUserId(userId);
            participantRepository.save(p);
        }
        return new SessionResponse(saved.getId(), saved.getType(), saved.getCreatorId(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public SessionListResponse listSessions(AuthUserPrincipal principal) {
        List<SessionResponse> items = participantRepository.findByUserId(principal.getUserId()).stream()
            .map(p -> imSessionRepository.findById(p.getSessionId()).orElse(null))
            .filter(s -> s != null)
            .map(s -> new SessionResponse(s.getId(), s.getType(), s.getCreatorId(), s.getCreatedAt()))
            .toList();
        return new SessionListResponse(items);
    }

    @Transactional(readOnly = true)
    public MessageListResponse listMessages(AuthUserPrincipal principal, Long sessionId) {
        assertParticipant(principal.getUserId(), sessionId);
        List<MessageResponse> items = messageRepository.findBySessionIdOrderByIdDesc(sessionId).stream()
            .map(m -> new MessageResponse(m.getId(), m.getSessionId(), m.getSenderId(), m.getType(), m.getContent(), m.getRecalled(), m.getSentAt()))
            .toList();
        return new MessageListResponse(items);
    }

    @Transactional
    public MessageResponse send(AuthUserPrincipal principal, Long sessionId, SendMessageRequest request) {
        assertParticipant(principal.getUserId(), sessionId);
        String type = request.type().trim().toUpperCase();

        if ("TEXT".equals(type) && request.content() != null) {
            Instant threshold = Instant.now().minus(10, ChronoUnit.SECONDS);
            if (messageRepository.findTopBySessionIdAndSenderIdAndTypeAndContentAndSentAtAfterOrderByIdDesc(
                sessionId, principal.getUserId(), "TEXT", request.content(), threshold).isPresent()) {
                Message existing = messageRepository.findTopBySessionIdAndSenderIdAndTypeAndContentAndSentAtAfterOrderByIdDesc(
                    sessionId, principal.getUserId(), "TEXT", request.content(), threshold).orElseThrow();
                return new MessageResponse(existing.getId(), existing.getSessionId(), existing.getSenderId(), existing.getType(), existing.getContent(), existing.getRecalled(), existing.getSentAt());
            }
        }

        Message message = new Message();
        message.setSessionId(sessionId);
        message.setSenderId(principal.getUserId());
        message.setType(type);
        message.setContent(request.content());
        Message saved = messageRepository.save(message);

        MessageResponse response = new MessageResponse(saved.getId(), saved.getSessionId(), saved.getSenderId(), saved.getType(), saved.getContent(), saved.getRecalled(), saved.getSentAt());

        for (ImSessionParticipant p : participantRepository.findBySessionId(sessionId)) {
            if (!p.getUserId().equals(principal.getUserId())) {
                MessageStatus status = new MessageStatus();
                status.setMessageId(saved.getId());
                status.setRecipientId(p.getUserId());
                status.setDeliveredAt(Instant.now());
                statusRepository.save(status);

                messagingTemplate.convertAndSendToUser(p.getUserId().toString(), "/queue/messages", response);
            }
        }

        return response;
    }

    @Transactional
    public void markRead(AuthUserPrincipal principal, Long messageId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Message not found"));
        MessageStatus status = statusRepository.findByMessageIdAndRecipientId(message.getId(), principal.getUserId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied"));
        if (status.getReadAt() == null) {
            status.setReadAt(Instant.now());
            statusRepository.save(status);
        }
    }

    @Transactional
    public void recall(AuthUserPrincipal principal, Long messageId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Message not found"));
        if (!message.getSenderId().equals(principal.getUserId())) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Not the sender");
        }
        if (message.getSentAt().isBefore(Instant.now().minus(5, ChronoUnit.MINUTES))) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Message can only be recalled within 5 minutes of sending");
        }
        message.setRecalled(true);
        messageRepository.save(message);
    }

    @Transactional
    public void deleteMessagesOlderThan(int days) {
        Instant threshold = Instant.now().minus(days, ChronoUnit.DAYS);
        messageRepository.deleteBySentAtBefore(threshold);
    }

    private void assertParticipant(Long userId, Long sessionId) {
        if (!participantRepository.existsBySessionIdAndUserId(sessionId, userId)) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }
}
