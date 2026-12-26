package com.finguard.api.repository;

import com.finguard.api.domain.ProcessedEvent;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository
        extends JpaRepository<
        ProcessedEvent,
        ProcessedEvent.ProcessedEventId
        > {
}