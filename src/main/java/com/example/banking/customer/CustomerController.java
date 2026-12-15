package com.example.banking.customer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/customers")
public class CustomerController {
    private final CustomerService service;
    public CustomerController(CustomerService service) { this.service = service; }
    public record NameUpdate(@NotBlank @Size(min=2,max=160) String fullName) {}
    public record Profile(UUID id, String customerNo, String fullName, String status, String email) {}
    @GetMapping("/me") Profile me(Authentication auth) { return service.getMe(UUID.fromString(auth.getName())); }
    @PatchMapping("/me") Profile update(@Valid @RequestBody NameUpdate request, Authentication auth) {
        return service.updateName(UUID.fromString(auth.getName()), request.fullName());
    }
}
