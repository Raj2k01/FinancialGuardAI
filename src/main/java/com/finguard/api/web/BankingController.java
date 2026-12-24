package com.finguard.api.web;
import com.finguard.api.service.BankingService;
import com.finguard.api.web.ApiDtos.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.*;
@RestController @RequestMapping("/api/v1")
public class BankingController {
  private final BankingService service;
  public BankingController(BankingService service) { this.service=service; }
  @PostMapping("/accounts")
  public ResponseEntity<AccountView> createAccount(@Valid @RequestBody CreateAccount request) {
    var result=service.createAccount(request);
    return ResponseEntity.created(URI.create("/api/v1/accounts/"+result.id())).body(result);
  }
  @GetMapping("/accounts/{id}") public AccountView getAccount(@PathVariable UUID id) { return service.getAccount(id); }
  @PostMapping("/transactions")
  public ResponseEntity<TransferView> createTransfer(@RequestHeader("Idempotency-Key") @NotBlank String key,@Valid @RequestBody CreateTransfer request) {
    if (key.isBlank() || key.length()>100) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid Idempotency-Key");
    var result=service.createTransfer(key,request);
    return ResponseEntity.status(HttpStatus.CREATED).body(result);
  }
  @GetMapping("/transactions/{id}") public TransferView getTransfer(@PathVariable UUID id) { return service.getTransfer(id); }
  @GetMapping("/accounts/{id}/transactions") public List<TransferView> listTransfers(@PathVariable UUID id) { return service.listTransfers(id); }
}
