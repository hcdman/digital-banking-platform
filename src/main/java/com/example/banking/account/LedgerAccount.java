package com.example.banking.account;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="ledger_accounts")
public class LedgerAccount {
    @Id private UUID id;
    @Column(name="account_code", nullable=false, unique=true, length=40) private String accountCode;
    @Column(name="account_type", nullable=false, length=30) private String accountType;
    @Column(name="currency_code", nullable=false, length=3, columnDefinition="char(3)") private String currencyCode;
    @Column(name="normal_side", nullable=false, length=6) private String normalSide;
    @Column(nullable=false, length=20) private String status;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected LedgerAccount() {}
    public LedgerAccount(String code, String currency) {
        id=UUID.randomUUID(); accountCode=code; accountType="CUSTOMER_LIABILITY"; currencyCode=currency;
        normalSide="CREDIT"; status="PENDING"; createdAt=Instant.now();
    }
    public UUID getId() { return id; }
    public void transition(String next) { status=next; }
}
