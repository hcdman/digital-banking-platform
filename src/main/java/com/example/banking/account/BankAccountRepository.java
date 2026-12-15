package com.example.banking.account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
public interface BankAccountRepository extends JpaRepository<BankAccount, UUID> {
    List<BankAccount> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    Optional<BankAccount> findByIdAndCustomerId(UUID id, UUID customerId);
    boolean existsByCustomerIdAndCurrencyCodeAndStatusIn(UUID customerId, String currency, List<String> statuses);
}
