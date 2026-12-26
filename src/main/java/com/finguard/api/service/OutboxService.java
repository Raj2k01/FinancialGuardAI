package com.finguard.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.finguard.api.domain.OutboxEvent;
import com.finguard.api.repository.OutboxEventRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OutboxService {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxService(
            OutboxEventRepository repository,
            ObjectMapper objectMapper
    ) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void saveEvent(
            UUID eventId,
            UUID aggregateId,
            String eventType,
            String topic,
            String messageKey,
            Object event
    ) {

        try {

            String payload =
                    objectMapper.writeValueAsString(event);

            OutboxEvent outboxEvent = new OutboxEvent(
                    eventId,
                    aggregateId,
                    eventType,
                    topic,
                    messageKey,
                    payload
            );

            repository.save(outboxEvent);

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Unable to serialize outbox event",
                    exception
            );
        }
    }
}