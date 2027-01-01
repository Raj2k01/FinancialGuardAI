package com.finguard.api.controller;

import com.finguard.api.domain.Transfer;
import com.finguard.api.dto.ml.TransactionFeatures;
import com.finguard.api.repository.TransferRepository;
import com.finguard.api.service.ml.TransactionFeatureExtractor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/ml/features")
public class TransactionFeatureController {

    private final TransferRepository transferRepository;
    private final TransactionFeatureExtractor featureExtractor;

    public TransactionFeatureController(
            TransferRepository transferRepository,
            TransactionFeatureExtractor featureExtractor
    ) {
        this.transferRepository = transferRepository;
        this.featureExtractor = featureExtractor;
    }

    @GetMapping("/{transferId}")
    public ResponseEntity<TransactionFeatures> getFeatures(
            @PathVariable UUID transferId
    ) {

        Transfer transfer = transferRepository
                .findById(transferId)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Transfer not found"
                        )
                );

        TransactionFeatures features =
                featureExtractor.extract(transfer);

        return ResponseEntity.ok(features);
    }
}