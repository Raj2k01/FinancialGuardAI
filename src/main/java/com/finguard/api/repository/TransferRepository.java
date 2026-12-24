package com.finguard.api.repository;
import com.finguard.api.domain.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface TransferRepository extends JpaRepository<Transfer,UUID> {
  Optional<Transfer> findByIdempotencyKey(String key);
  List<Transfer> findByAccountIdOrderByCreatedAtDesc(UUID accountId);
}
