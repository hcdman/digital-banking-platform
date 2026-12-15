package com.example.banking.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BootstrapAdmin implements ApplicationRunner {
    private final AuthUserRepository users;
    private final String email;
    private final String password;
    public BootstrapAdmin(AuthUserRepository users,
                          @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String email,
                          @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String password) {
        this.users=users; this.email=email; this.password=password;
    }
    @Override @Transactional
    public void run(ApplicationArguments args) {
        if(email.isBlank() && password.isBlank()) return;
        if(email.isBlank() || password.length()<12) throw new IllegalStateException("Set both BOOTSTRAP_ADMIN_EMAIL and a BOOTSTRAP_ADMIN_PASSWORD of at least 12 characters");
        if(!users.existsByEmail(email.trim().toLowerCase()))
            users.save(new AuthUser(email,new BCryptPasswordEncoder().encode(password),"ADMIN"));
    }
}
