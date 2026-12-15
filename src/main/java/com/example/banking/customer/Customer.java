package com.example.banking.customer;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customers")
public class Customer {
    @Id private UUID id;
    @Column(name = "customer_no", nullable = false, unique = true, length = 32) private String customerNo;
    @Column(name = "auth_user_id", nullable = false, unique = true) private UUID authUserId;
    @Column(name = "full_name", nullable = false, length = 160) private String fullName;
    @Column(name = "customer_type", nullable = false, length = 20) private String customerType;
    @Column(nullable = false, length = 20) private String status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    protected Customer() {}
    public static Customer register(String customerNo, UUID authUserId, String fullName) {
        var c = new Customer(); c.id = UUID.randomUUID(); c.customerNo = customerNo; c.authUserId = authUserId;
        c.fullName = fullName; c.customerType = "PERSON"; c.status = "ACTIVE";
        c.createdAt = Instant.now(); c.updatedAt = c.createdAt; return c;
    }
    public UUID getId() { return id; }
    public String getCustomerNo() { return customerNo; }
    public UUID getAuthUserId() { return authUserId; }
    public String getFullName() { return fullName; }
    public String getStatus() { return status; }
    public void updateName(String fullName) { this.fullName = fullName; this.updatedAt = Instant.now(); }
}
