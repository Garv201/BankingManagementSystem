package com.example.bank_backend.service;

import com.example.bank_backend.entity.Account;
import com.example.bank_backend.entity.TransactionRecord;
import com.example.bank_backend.repository.AccountRepository;
import com.example.bank_backend.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Optional;
import java.util.List;

@Service
public class AccountService {
    private final AccountRepository accountRepo;
    private final TransactionRepository txnRepo;

    public AccountService(AccountRepository accountRepo, TransactionRepository txnRepo) {
        this.accountRepo = accountRepo;
        this.txnRepo = txnRepo;
    }

    public Account createAccount(Long customerId, BigDecimal initialDeposit) {
        Account acc = new Account();
        acc.setAccountNumber(generateAccountNumber());
        acc.setCustomerId(customerId);
        acc.setBalance(initialDeposit == null ? BigDecimal.ZERO : initialDeposit);
        return accountRepo.save(acc);
    }

    public Optional<Account> getByAccountNumber(String accNo){
        return accountRepo.findByAccountNumber(accNo);
    }

    @Transactional
    public TransactionRecord deposit(String accountNumber, BigDecimal amount, Long performedBy) {
        Account acc = accountRepo.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        acc.setBalance(acc.getBalance().add(amount));
        accountRepo.save(acc);

        String txnRef = UUID.randomUUID().toString();
        TransactionRecord t = new TransactionRecord();
        t.setTxnRef(txnRef);
        t.setAccountId(acc.getId());
        t.setType("DEPOSIT");
        t.setAmount(amount);
        t.setBalanceAfter(acc.getBalance());
        t.setPerformedBy(performedBy);
        return txnRepo.save(t);
    }

    @Transactional
    public TransactionRecord withdraw(String accountNumber, BigDecimal amount, Long performedBy) {
        Account acc = accountRepo.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new RuntimeException("Account not found"));
        if (acc.getBalance().compareTo(amount) < 0) throw new RuntimeException("Insufficient funds");
        acc.setBalance(acc.getBalance().subtract(amount));
        accountRepo.save(acc);

        String txnRef = UUID.randomUUID().toString();
        TransactionRecord t = new TransactionRecord();
        t.setTxnRef(txnRef);
        t.setAccountId(acc.getId());
        t.setType("WITHDRAW");
        t.setAmount(amount);
        t.setBalanceAfter(acc.getBalance());
        t.setPerformedBy(performedBy);
        return txnRepo.save(t);
    }

    @Transactional
    public void transfer(String fromAccNo, String toAccNo, BigDecimal amount, String txnRef, Long performedBy) {
        if (txnRepo.existsByTxnRef(txnRef)) {
            throw new RuntimeException("Duplicate txnRef");
        }

        // lock in deterministic order to avoid deadlocks
        String a1 = fromAccNo.compareTo(toAccNo) <= 0 ? fromAccNo : toAccNo;
        String a2 = fromAccNo.compareTo(toAccNo) <= 0 ? toAccNo : fromAccNo;

        Account acc1 = accountRepo.findByAccountNumberForUpdate(a1)
                .orElseThrow(() -> new RuntimeException("Account not found: " + a1));
        Account acc2 = accountRepo.findByAccountNumberForUpdate(a2)
                .orElseThrow(() -> new RuntimeException("Account not found: " + a2));

        Account fromAcc = acc1.getAccountNumber().equals(fromAccNo) ? acc1 : acc2;
        Account toAcc = acc1.getAccountNumber().equals(toAccNo) ? acc1 : acc2;

        if (fromAcc.getBalance().compareTo(amount) < 0) throw new RuntimeException("Insufficient funds");

        fromAcc.setBalance(fromAcc.getBalance().subtract(amount));
        toAcc.setBalance(toAcc.getBalance().add(amount));
        accountRepo.save(fromAcc);
        accountRepo.save(toAcc);

        TransactionRecord debit = new TransactionRecord();
        debit.setTxnRef(txnRef);
        debit.setAccountId(fromAcc.getId());
        debit.setType("TRANSFER_DEBIT");
        debit.setAmount(amount);
        debit.setBalanceAfter(fromAcc.getBalance());
        debit.setPerformedBy(performedBy);
        txnRepo.save(debit);

        TransactionRecord credit = new TransactionRecord();
        credit.setTxnRef(txnRef + "-C");
        credit.setAccountId(toAcc.getId());
        credit.setType("TRANSFER_CREDIT");
        credit.setAmount(amount);
        credit.setBalanceAfter(toAcc.getBalance());
        credit.setPerformedBy(performedBy);
        txnRepo.save(credit);
    }

    public List<TransactionRecord> getTransactionsForAccount(String accNo) {
        Account acc = accountRepo.findByAccountNumber(accNo).orElseThrow(() -> new RuntimeException("Account not found"));
        return txnRepo.findByAccountIdOrderByCreatedAtDesc(acc.getId());
    }

    private String generateAccountNumber() {
        return "BANK" + System.currentTimeMillis() + (int)(Math.random() * 9000 + 1000);
    }
}
