package com.finguard.api.service;

import com.finguard.api.domain.*;
import com.finguard.api.repository.*;
import com.finguard.api.web.ApiDtos.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BankingService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;

    public BankingService(
            AccountRepository accountRepository,
            TransferRepository transferRepository
    ) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
    }

    @Transactional
    public AccountView createAccount(CreateAccount request) {

        if (accountRepository.existsByAccountNumber(request.accountNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Account number already exists"
            );
        }

        Account account = new Account(
                request.accountNumber(),
                request.ownerName(),
                request.currency()
        );

        Account savedAccount = accountRepository.save(account);

        return AccountView.from(savedAccount);
    }

    @Transactional(readOnly = true)
    public AccountView getAccount(UUID id) {

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));

        return AccountView.from(account);
    }

    @Transactional
    public TransferView createTransfer(
            String idempotencyKey,
            CreateTransfer request
    ) {

        Optional<Transfer> existing =
                transferRepository.findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            return replayOrConflict(existing.get(), request);
        }

        Account account = accountRepository.findById(request.accountId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Account is not active"
            );
        }

        if (account.getAccountNumber().equals(request.destinationAccount())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Self transfer not allowed"
            );
        }

        Transfer transfer = new Transfer(
                account,
                idempotencyKey,
                request.amount(),
                request.destinationAccount()
        );

        Transfer savedTransfer = transferRepository.save(transfer);

        return TransferView.from(savedTransfer);
    }

    private TransferView replayOrConflict(
            Transfer previous,
            CreateTransfer request
    ) {

        boolean sameRequest =
                previous.getAccount().getId().equals(request.accountId())
                        && previous.getAmount().compareTo(request.amount()) == 0
                        && previous.getDestinationAccount().equals(
                        request.destinationAccount()
                );

        if (!sameRequest) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Idempotency key reused with different payload"
            );
        }

        return TransferView.from(previous);
    }

    @Transactional(readOnly = true)
    public TransferView getTransfer(UUID id) {

        Transfer transfer = transferRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"
                ));

        return TransferView.from(transfer);
    }

    @Transactional(readOnly = true)
    public List<TransferView> listTransfers(UUID accountId) {

        if (!accountRepository.existsById(accountId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Account not found"
            );
        }

        return transferRepository
                .findByAccountIdOrderByCreatedAtDesc(accountId)
                .stream()
                .map(TransferView::from)
                .toList();
    }
}