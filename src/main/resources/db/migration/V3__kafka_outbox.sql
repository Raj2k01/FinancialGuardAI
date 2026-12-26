CREATE TABLE outbox_events (

    id UUID PRIMARY KEY,

    aggregate_id UUID NOT NULL,

    event_type VARCHAR(100) NOT NULL,

    topic VARCHAR(150) NOT NULL,

    message_key VARCHAR(100) NOT NULL,

    payload TEXT NOT NULL,

    published BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL,

    published_at TIMESTAMPTZ
);

CREATE INDEX idx_outbox_unpublished
ON outbox_events(created_at)
WHERE published = FALSE;


CREATE TABLE processed_events (

    event_id UUID NOT NULL,

    consumer_name VARCHAR(100) NOT NULL,

    processed_at TIMESTAMPTZ NOT NULL,

    PRIMARY KEY (event_id, consumer_name)
);