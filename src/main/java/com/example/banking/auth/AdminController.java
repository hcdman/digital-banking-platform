package com.example.banking.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/admin") @PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AuthService service;
    public AdminController(AuthService service){this.service=service;}
    public record OperatorRequest(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(min=12,max=72) String password){}
    @PostMapping("/operators")
    AuthService.UserResponse createOperator(@Valid @RequestBody OperatorRequest request, Authentication auth){
        return service.createOperator(request.email(),request.password(),auth.getName());
    }
}
