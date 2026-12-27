package com.finguard.api.service;
import com.finguard.api.domain.*;
import com.finguard.api.repository.*;
import com.finguard.api.web.ApiDtos.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@Service
public class BankingService {
  private final AccountRepository accounts;
  private final TransferRepository transfers;
  public BankingService(AccountRepository accounts,TransferRepository transfers) { this.accounts=accounts; this.transfers=transfers; }
  @Transactional
  public AccountView createAccount(CreateAccount request) {
    if (accounts.existsByAccountNumber(request.accountNumber())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Account number already exists");
    return AccountView.from(accounts.save(new Account(request.accountNumber(),request.ownerName(),request.currency())));
  }
  @Transactional(readOnly=true)
  public AccountView getAccount(UUID id) { return AccountView.from(accounts.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Account not found"))); }
  @Transactional
  public TransferView createTransfer(String key,CreateTransfer request) {
    var existing=transfers.findByIdempotencyKey(key);
    if (existing.isPresent()) return replayOrConflict(existing.get(),request);
    Account account=accounts.findById(request.accountId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Account not found"));
    if (account.getStatus()!=AccountStatus.ACTIVE) throw new ResponseStatusException(HttpStatus.CONFLICT,"Account is not active");
    if (account.getAccountNumber().equals(request.destinationAccount())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Self transfer not allowed");
    // Phase 1 records an instruction only. No balance is debited or money moved.
    return TransferView.from(transfers.save(new Transfer(account,key,request.amount(),request.destinationAccount())));
  }
  private TransferView replayOrConflict(Transfer previous,CreateTransfer request) {
    if (!previous.getAccount().getId().equals(request.accountId()) || previous.getAmount().compareTo(request.amount())!=0 || !previous.getDestinationAccount().equals(request.destinationAccount()))
      throw new ResponseStatusException(HttpStatus.CONFLICT,"Idempotency key reused with different payload");
    return TransferView.from(previous);
  }
  @Transactional(readOnly=true)
  public TransferView getTransfer(UUID id) { return TransferView.from(transfers.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Transaction not found"))); }
  @Transactional(readOnly=true)
  public List<TransferView> listTransfers(UUID accountId) {
    if (!accounts.existsById(accountId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Account not found");
    return transfers.findByAccountIdOrderByCreatedAtDesc(accountId).stream().map(TransferView::from).toList();
  }
}
