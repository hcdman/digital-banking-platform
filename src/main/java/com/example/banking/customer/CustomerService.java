package com.example.banking.customer;

import com.example.banking.auth.AuthUserRepository;
import com.example.banking.common.AuditRecord;
import com.example.banking.common.AuditRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Service
public class CustomerService {
    private final CustomerRepository customers; private final AuthUserRepository users; private final AuditRepository audits;
    public CustomerService(CustomerRepository customers, AuthUserRepository users, AuditRepository audits) {
        this.customers = customers; this.users = users; this.audits = audits;
    }
    @Transactional(readOnly=true)
    public CustomerController.Profile getMe(UUID userId) {
        Customer c = customers.findByAuthUserId(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found"));
        String email = users.findById(userId).orElseThrow().getEmail();
        return new CustomerController.Profile(c.getId(), c.getCustomerNo(), c.getFullName(), c.getStatus(), email);
    }
    @Transactional
    public CustomerController.Profile updateName(UUID userId, String name) {
        Customer c = customers.findByAuthUserId(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found"));
        c.updateName(name.trim()); audits.save(new AuditRecord(userId.toString(), "CUSTOMER_PROFILE_UPDATED", "CUSTOMER", c.getId()));
        return getMe(userId);
    }
}
