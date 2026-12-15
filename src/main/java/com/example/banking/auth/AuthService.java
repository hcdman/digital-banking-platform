package com.example.banking.auth;

import com.example.banking.common.AuditRecord;
import com.example.banking.common.AuditRepository;
import com.example.banking.customer.Customer;
import com.example.banking.customer.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

@Service
public class AuthService {
    private final AuthUserRepository users; private final CustomerRepository customers; private final AuditRepository audits;
    private final JwtEncoder encoder; private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final Duration ttl;
    public AuthService(AuthUserRepository users, CustomerRepository customers, AuditRepository audits, JwtEncoder encoder,
                       @Value("${banking.security.token-ttl:PT30M}") Duration ttl) {
        this.users = users; this.customers = customers; this.audits = audits; this.encoder = encoder; this.ttl = ttl;
    }
    public record RegisterRequest(String email, String password, String fullName) {}
    public record LoginRequest(String email, String password) {}
    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
    public record UserResponse(UUID id, String email, String role, UUID customerId, String customerNo, String fullName) {}

    @Transactional
    public UserResponse register(RegisterRequest request) {
        validatePasswordBytes(request.password());
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        AuthUser user = users.save(new AuthUser(email, passwords.encode(request.password()), "CUSTOMER"));
        String customerNo = "CUS-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        Customer customer = customers.save(Customer.register(customerNo, user.getId(), request.fullName().trim()));
        audits.save(new AuditRecord(email, "CUSTOMER_REGISTERED", "CUSTOMER", customer.getId()));
        return new UserResponse(user.getId(), email, user.getRole(), customer.getId(), customerNo, customer.getFullName());
    }
    public TokenResponse login(LoginRequest request) {
        AuthUser user = users.findByEmail(request.email().trim().toLowerCase())
                .filter(u -> u.getStatus().equals("ACTIVE") && passwords.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("digital-banking").issuedAt(now).expiresAt(now.plus(ttl))
                .subject(user.getId().toString()).claim("email", user.getEmail()).claim("role", user.getRole()).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build(), claims)).getTokenValue();
        audits.save(new AuditRecord(user.getEmail(), "LOGIN", "AUTH_USER", user.getId()));
        return new TokenResponse(token, "Bearer", ttl.toSeconds());
    }
    @Transactional
    public UserResponse createOperator(String emailInput, String password, String actor) {
        validatePasswordBytes(password);
        String email=emailInput.trim().toLowerCase();
        if(users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Email is already registered");
        AuthUser user=users.save(new AuthUser(email,passwords.encode(password),"OPERATOR"));
        audits.save(new AuditRecord(actor,"OPERATOR_CREATED","AUTH_USER",user.getId()));
        return new UserResponse(user.getId(),email,user.getRole(),null,null,null);
    }
    private void validatePasswordBytes(String password) {
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be at most 72 UTF-8 bytes");
    }
}
