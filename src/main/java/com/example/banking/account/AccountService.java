package com.example.banking.account;

import com.example.banking.auth.AuthUserRepository;
import com.example.banking.common.AuditRecord;
import com.example.banking.common.AuditRepository;
import com.example.banking.customer.Customer;
import com.example.banking.customer.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class AccountService {
    private final BankAccountRepository accounts; private final LedgerAccountRepository ledgerAccounts;
    private final CustomerRepository customers; private final AuthUserRepository users; private final AuditRepository audits;
    private final JdbcTemplate jdbc; private final Set<String> currencies;
    public AccountService(BankAccountRepository accounts, LedgerAccountRepository ledgerAccounts, CustomerRepository customers,
                          AuthUserRepository users, AuditRepository audits, JdbcTemplate jdbc,
                          @Value("${banking.accounts.supported-currencies:VND,USD}") String currencies) {
        this.accounts=accounts; this.ledgerAccounts=ledgerAccounts; this.customers=customers; this.users=users;
        this.audits=audits; this.jdbc=jdbc;
        this.currencies=Arrays.stream(currencies.split(",")).map(String::trim).map(String::toUpperCase).filter(s->!s.isBlank()).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
    public record AccountView(UUID id, String accountNo, String currency, String status, long postedBalanceMinor) {}
    @Transactional
    public AccountView open(UUID userId, String currency) {
        Customer customer=customers.findByAuthUserId(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Customer profile not found"));
        if (!customer.getStatus().equals("ACTIVE")) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Customer is not active");
        String code=currency.toUpperCase(); if(!currencies.contains(code)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Currency is not supported");
        if(accounts.existsByCustomerIdAndCurrencyCodeAndStatusIn(customer.getId(),code,List.of("PENDING","ACTIVE","FROZEN")))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"An account for this currency already exists");
        long serial=jdbc.queryForObject("select nextval('bank_account_number_seq')",Long.class);
        String number=String.format("%012d",serial);
        LedgerAccount ledger=ledgerAccounts.save(new LedgerAccount("CUST-"+number,code));
        BankAccount account=accounts.save(new BankAccount(customer.getId(),ledger.getId(),number,code));
        audits.save(new AuditRecord(userId.toString(),"ACCOUNT_OPEN_REQUESTED","BANK_ACCOUNT",account.getId()));
        return view(account);
    }
    @Transactional(readOnly=true)
    public List<AccountView> mine(UUID userId) {
        Customer customer=customers.findByAuthUserId(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Customer profile not found"));
        return accounts.findAllByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream().map(this::view).toList();
    }
    @Transactional(readOnly=true)
    public AccountView get(UUID accountId, UUID userId, boolean staff) {
        BankAccount account=accounts.findById(accountId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Account not found"));
        if(!staff){Customer customer=customers.findByAuthUserId(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Customer profile not found"));
            if(!account.getCustomerId().equals(customer.getId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Account not found");}
        return view(account);
    }
    @Transactional
    public AccountView transition(UUID accountId, UUID actorId, String action) {
        BankAccount account=accounts.findById(accountId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Account not found"));
        String from=account.getStatus(); String to=switch(action){
            case "approve" -> { if(!from.equals("PENDING")) throw conflict(); yield "ACTIVE"; }
            case "freeze" -> { if(!from.equals("ACTIVE")) throw conflict(); yield "FROZEN"; }
            case "unfreeze" -> { if(!from.equals("FROZEN")) throw conflict(); yield "ACTIVE"; }
            case "close" -> { if(!Set.of("ACTIVE","FROZEN").contains(from)) throw conflict();
                if(account.getPostedBalanceMinor()!=0) throw new ResponseStatusException(HttpStatus.CONFLICT,"Account balance must be zero before closing"); yield "CLOSED"; }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown account action");
        };
        account.transition(to);
        ledgerAccounts.findById(account.getLedgerAccountId()).orElseThrow().transition(to);
        String email=users.findById(actorId).map(u->u.getEmail()).orElse(actorId.toString());
        audits.save(new AuditRecord(email,"ACCOUNT_"+to,"BANK_ACCOUNT",account.getId())); return view(account);
    }
    private ResponseStatusException conflict(){return new ResponseStatusException(HttpStatus.CONFLICT,"Transition is not allowed from the current account status");}
    private AccountView view(BankAccount a){return new AccountView(a.getId(),a.getAccountNo(),a.getCurrencyCode(),a.getStatus(),a.getPostedBalanceMinor());}
}
