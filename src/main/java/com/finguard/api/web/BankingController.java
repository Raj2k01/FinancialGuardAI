package com.finguard.api.web;

import com.finguard.api.service.BankingService;
import com.finguard.api.web.ApiDtos.*;

import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class BankingController {

    private final BankingService bankingService;

    public BankingController(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    @PostMapping("/accounts")
    public ResponseEntity<AccountView> createAccount(
            @Valid @RequestBody CreateAccount request
    ) {

        AccountView result = bankingService.createAccount(request);

        return ResponseEntity
                .created(URI.create("/api/v1/accounts/" + result.id()))
                .body(result);
    }

    @GetMapping("/accounts/{id}")
    public AccountView getAccount(@PathVariable UUID id) {
        return bankingService.getAccount(id);
    }

    @PostMapping("/transactions")
    public ResponseEntity<TransferView> createTransfer(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreateTransfer request
    ) {

        if (key.isBlank() || key.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Idempotency-Key"
            );
        }

        TransferView result = bankingService.createTransfer(key, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(result);
    }

    @GetMapping("/transactions/{id}")
    public TransferView getTransfer(@PathVariable UUID id) {
        return bankingService.getTransfer(id);
    }

    @GetMapping("/accounts/{id}/transactions")
    public List<TransferView> listTransfers(@PathVariable UUID id) {
        return bankingService.listTransfers(id);
    }
}