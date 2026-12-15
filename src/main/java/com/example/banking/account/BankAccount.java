package com.example.banking.account;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="bank_accounts")
public class BankAccount {
    @Id private UUID id;
    @Column(name="customer_id", nullable=false) private UUID customerId;
    @Column(name="ledger_account_id", nullable=false, unique=true) private UUID ledgerAccountId;
    @Column(name="account_no", nullable=false, unique=true, length=32) private String accountNo;
    @Column(name="currency_code", nullable=false, length=3, columnDefinition="char(3)") private String currencyCode;
    @Column(nullable=false, length=20) private String status;
    @Column(name="posted_balance_minor", nullable=false) private long postedBalanceMinor;
    @Version @Column(nullable=false) private long version;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected BankAccount() {}
    public BankAccount(UUID customerId, UUID ledgerId, String accountNo, String currency) {
        id=UUID.randomUUID(); this.customerId=customerId; ledgerAccountId=ledgerId; this.accountNo=accountNo;
        currencyCode=currency; status="PENDING"; postedBalanceMinor=0; version=0; createdAt=Instant.now(); updatedAt=createdAt;
    }
    public UUID getId(){return id;} public UUID getCustomerId(){return customerId;} public String getAccountNo(){return accountNo;}
    public UUID getLedgerAccountId(){return ledgerAccountId;}
    public String getCurrencyCode(){return currencyCode;} public String getStatus(){return status;}
    public long getPostedBalanceMinor(){return postedBalanceMinor;}
    public void transition(String next){status=next; updatedAt=Instant.now();}
}
