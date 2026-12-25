package com.finguard.api.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="transactions")
public class Transfer {
  @Id public UUID id;
  @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="account_id") public Account account;
  @Column(name="idempotency_key",nullable=false,unique=true) public String idempotencyKey;
  @Column(nullable=false,precision=19,scale=2) public BigDecimal amount;
  @Column(nullable=false,length=3) public String currency;
  @Column(name="destination_account",nullable=false) public String destinationAccount;
  @Enumerated(EnumType.STRING) @Column(nullable=false) public TransactionStatus status;
  @Column(name="created_at",nullable=false) public Instant createdAt;
  protected Transfer() {}
  public Transfer(Account account,String key,BigDecimal amount,String destination) {
    id=UUID.randomUUID(); this.account=account; idempotencyKey=key; this.amount=amount;
    currency=account.getCurrency(); destinationAccount=destination;
    status=TransactionStatus.PENDING; createdAt=Instant.now();
  }
}
