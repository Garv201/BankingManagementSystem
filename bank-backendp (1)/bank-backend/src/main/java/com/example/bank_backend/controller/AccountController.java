package com.example.bank_backend.controller;

import com.example.bank_backend.dto.CreateAccountRequest;
import com.example.bank_backend.dto.TransferRequest;
import com.example.bank_backend.entity.Account;
import com.example.bank_backend.entity.TransactionRecord;
import com.example.bank_backend.service.AccountService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@CrossOrigin(origins = "http://localhost:3000")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) { this.accountService = accountService; }

    @PostMapping
    public ResponseEntity<?> createAccount(@RequestBody CreateAccountRequest req) {
        Account acc = accountService.createAccount(req.getCustomerId(), req.getInitialDeposit());
        return ResponseEntity.ok(acc);
    }

    @PostMapping("/{accNo}/deposit")
    public ResponseEntity<?> deposit(@PathVariable String accNo, @RequestParam String amount) {
        Long performedBy = getAuthenticatedUserId();
        TransactionRecord t = accountService.deposit(accNo, new BigDecimal(amount), performedBy);
        return ResponseEntity.ok(t);
    }

    @PostMapping("/{accNo}/withdraw")
    public ResponseEntity<?> withdraw(@PathVariable String accNo, @RequestParam String amount) {
        Long performedBy = getAuthenticatedUserId();
        TransactionRecord t = accountService.withdraw(accNo, new BigDecimal(amount), performedBy);
        return ResponseEntity.ok(t);
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(@RequestBody TransferRequest req) {
        Long performedBy = getAuthenticatedUserId();
        accountService.transfer(req.getFromAccount(), req.getToAccount(), req.getAmount(), req.getTxnRef(), performedBy);
        return ResponseEntity.ok("Transfer successful");
    }

    @GetMapping("/{accNo}/transactions")
    public ResponseEntity<?> transactions(@PathVariable String accNo) {
        try {
            List<TransactionRecord> txns = accountService.getTransactionsForAccount(accNo);
            return ResponseEntity.ok(txns);
        } catch (RuntimeException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }

    private Long getAuthenticatedUserId() {
        try {
            String principal = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            return principal == null ? null : Long.valueOf(principal);
        } catch (Exception ex) {
            return null;
        }
    }
}
