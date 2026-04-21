package com.petplatform.messaging.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "sender_id", nullable = false)
    private Long senderId;

    @Column(nullable = false, length = 16)
    private String type;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "image_path", length = 512)
    private String imagePath;

    @Column(name = "image_fingerprint", length = 64)
    private String imageFingerprint;

    @Column(nullable = false)
    private Boolean recalled = false;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @PrePersist
    public void onCreate() {
        this.sentAt = Instant.now();
        if (this.recalled == null) {
            this.recalled = false;
        }
    }

    public Long getId() { return id; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getSenderId() { return senderId; }
    public void setSenderId(Long senderId) { this.senderId = senderId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public String getImageFingerprint() { return imageFingerprint; }
    public void setImageFingerprint(String imageFingerprint) { this.imageFingerprint = imageFingerprint; }
    public Boolean getRecalled() { return recalled; }
    public void setRecalled(Boolean recalled) { this.recalled = recalled; }
    public Instant getSentAt() { return sentAt; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
