package com.example.banking.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service;
    public AuthController(AuthService service) { this.service = service; }
    public record Registration(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(min=12,max=72) String password,
                               @NotBlank @Size(min=2,max=160) String fullName) {}
    public record Login(@NotBlank @Email String email, @NotBlank String password) {}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    AuthService.UserResponse register(@Valid @RequestBody Registration req) {
        return service.register(new AuthService.RegisterRequest(req.email(), req.password(), req.fullName()));
    }
    @PostMapping("/login") AuthService.TokenResponse login(@Valid @RequestBody Login req) {
        return service.login(new AuthService.LoginRequest(req.email(), req.password()));
    }
}
