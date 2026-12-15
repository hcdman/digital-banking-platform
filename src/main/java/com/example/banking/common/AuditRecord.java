package com.example.banking.common;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_records")
public class AuditRecord {
    @Id private UUID id;
    @Column(nullable = false, length = 120) private String actor;
    @Column(nullable = false, length = 80) private String action;
    @Column(name = "target_type", nullable = false, length = 80) private String targetType;
    @Column(name = "target_id", nullable = false) private UUID targetId;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected AuditRecord() {}
    public AuditRecord(String actor, String action, String targetType, UUID targetId) {
        this.id = UUID.randomUUID(); this.actor = actor; this.action = action;
        this.targetType = targetType; this.targetId = targetId; this.createdAt = Instant.now();
    }
}
