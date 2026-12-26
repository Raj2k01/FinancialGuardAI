package com.finguard.api.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processed_events")
@IdClass(ProcessedEvent.ProcessedEventId.class)
public class ProcessedEvent {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Id
    @Column(name = "consumer_name")
    private String consumerName;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedEvent() {
    }

    public ProcessedEvent(
            UUID eventId,
            String consumerName
    ) {
        this.eventId = eventId;
        this.consumerName = consumerName;
        this.processedAt = Instant.now();
    }

    public UUID getEventId() {
        return eventId;
    }

    public static class ProcessedEventId
            implements java.io.Serializable {

        public UUID eventId;
        public String consumerName;

        public ProcessedEventId() {
        }

        public ProcessedEventId(
                UUID eventId,
                String consumerName
        ) {
            this.eventId = eventId;
            this.consumerName = consumerName;
        }

        @Override
        public boolean equals(Object object) {

            if (this == object) {
                return true;
            }

            if (!(object instanceof ProcessedEventId other)) {
                return false;
            }

            return java.util.Objects.equals(
                    eventId,
                    other.eventId
            ) && java.util.Objects.equals(
                    consumerName,
                    other.consumerName
            );
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(
                    eventId,
                    consumerName
            );
        }
    }
}