package com.finguard.api.domain;

import jakarta.persistence.*;
import org.apache.kafka.common.protocol.types.Field;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class Transfer {

  @Id
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY,optional = false)
  @JoinColumn(name = "account_id", nullable = false)
  private Account account;

  @Column(name = "idempotency_key", nullable = false, unique = true)
  private String idempotencyKey;

  @Column(nullable = false, precision = 19, scale = 2)
  private BigDecimal amount;

  @Column(nullable = false, length = 3)
  private String currency;

  @Column(name="destination_account", nullable = false)
  private String destinationAccount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private TransactionStatus status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }

  public TransactionStatus getStatus() {
    return status;
  }

  public void setStatus(TransactionStatus status) {
    this.status = status;
  }

  public String getDestinationAccount() {
    return destinationAccount;
  }

  public void setDestinationAccount(String destinationAccount) {
    this.destinationAccount = destinationAccount;
  }

  public String getCurrency() {
    return currency;
  }

  public void setCurrency(String currency) {
    this.currency = currency;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public void setIdempotencyKey(String idempotencyKey) {
    this.idempotencyKey = idempotencyKey;
  }

  public Account getAccount() {
    return account;
  }

  public void setAccount(Account account) {
    this.account = account;
  }

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }



  protected Transfer(){}

  public Transfer(
          Account account,
          String idempotencyKey,
          BigDecimal amount,
          String destinationAccount
  ){
    this.id=UUID.randomUUID();
    this.account=account;
    this.idempotencyKey=idempotencyKey;
    this.amount=amount;
    this.currency= account.getCurrency();
    this.destinationAccount=destinationAccount;
    this.status=TransactionStatus.PENDING;
    this.createdAt=Instant.now();
  }


}