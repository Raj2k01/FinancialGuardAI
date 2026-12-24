package com.finguard.api.domain;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="accounts")
public class Account {
  @Id public UUID id;
  @Column(name="account_number",nullable=false,unique=true) public String accountNumber;
  @Column(name="owner_name",nullable=false) public String ownerName;
  @Column(nullable=false,length=3) public String currency;
  @Enumerated(EnumType.STRING) @Column(nullable=false) public AccountStatus status;
  @Column(name="created_at",nullable=false) public Instant createdAt;
  protected Account() {}
  public Account(String number,String owner,String currency) {
    id=UUID.randomUUID(); accountNumber=number; ownerName=owner; this.currency=currency;
    status=AccountStatus.ACTIVE; createdAt=Instant.now();
  }
}
