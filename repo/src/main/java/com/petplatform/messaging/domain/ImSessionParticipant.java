package com.petplatform.messaging.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;

@Entity
@Table(name = "im_session_participants")
@IdClass(ImSessionParticipant.Key.class)
public class ImSessionParticipant {

    @Id
    @Column(name = "session_id")
    private Long sessionId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    @PrePersist
    public void onCreate() {
        this.joinedAt = Instant.now();
    }

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public static class Key implements Serializable {
        private Long sessionId;
        private Long userId;

        public Key() {}

        public Key(Long sessionId, Long userId) {
            this.sessionId = sessionId;
            this.userId = userId;
        }
    }
}
