package com.finguard.api.controller;

import com.finguard.api.dto.ml.TransactionFeatures;
import com.finguard.api.service.ml.TransactionFeatureExtractor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/ml/features")
public class TransactionFeatureController {

    private final TransactionFeatureExtractor featureExtractor;

    public TransactionFeatureController(
            TransactionFeatureExtractor featureExtractor
    ) {
        this.featureExtractor = featureExtractor;
    }

    @GetMapping("/{transferId}")
    public ResponseEntity<TransactionFeatures> getFeatures(
            @PathVariable UUID transferId
    ) {

        TransactionFeatures features =
                featureExtractor.extractByTransferId(transferId);

        return ResponseEntity.ok(features);
    }
}