package com.example.banking.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/accounts")
public class AccountController {
    private final AccountService service;
    public AccountController(AccountService service){this.service=service;}
    public record OpenRequest(@NotBlank @Pattern(regexp="[A-Za-z]{3}") String currency){}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    AccountService.AccountView open(@Valid @RequestBody OpenRequest req, Authentication auth){return service.open(UUID.fromString(auth.getName()),req.currency());}
    @GetMapping("/me") List<AccountService.AccountView> mine(Authentication auth){return service.mine(UUID.fromString(auth.getName()));}
    @GetMapping("/{id}") AccountService.AccountView get(@PathVariable UUID id, Authentication auth){
        boolean staff=auth.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN")||a.getAuthority().equals("ROLE_OPERATOR"));
        return service.get(id,UUID.fromString(auth.getName()),staff);
    }
    @PostMapping("/{id}/{action}") @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    AccountService.AccountView transition(@PathVariable UUID id,@PathVariable @Pattern(regexp="approve|freeze|unfreeze|close") String action,Authentication auth){
        return service.transition(id,UUID.fromString(auth.getName()),action);
    }
}
