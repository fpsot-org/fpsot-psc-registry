-- SPDX-License-Identifier: Apache-2.0
-- The outbox of the capability, in the layout of the Debezium outbox event router: one row per
-- CloudEvents envelope, written in the transaction that completes the filing (CAP-410, CAP-508).
SET lock_timeout = '5s';

CREATE TABLE registry.outbox_event (
    id uuid NOT NULL,
    aggregatetype varchar(255) NOT NULL,
    aggregateid varchar(255) NOT NULL,
    type varchar(255) NOT NULL,
    payload jsonb NOT NULL,
    created_at timestamptz NOT NULL,
    published_at timestamptz,
    CONSTRAINT outbox_event_pk PRIMARY KEY (id)
);

CREATE INDEX outbox_event_unpublished_ix
ON registry.outbox_event (created_at) WHERE published_at IS NULL;
