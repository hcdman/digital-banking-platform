package com.example.banking.account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface LedgerAccountRepository extends JpaRepository<LedgerAccount, UUID> {}
