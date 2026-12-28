-- SPDX-License-Identifier: Apache-2.0
-- The filings of the registers, their salts and the idempotency keys of the writes (CAP-400,
-- CAP-401). The sealed bytes and the salt of a filing die together on destruction; its chain
-- entry stays (LOG-081). No foreign key leaves the schema registry (CAP-402).
SET lock_timeout = '5s';

CREATE TABLE registry.filing (
    id uuid NOT NULL,
    register_code varchar(63) NOT NULL,
    sequence bigint,
    previous_commitment varchar(64),
    filing_type varchar(63) NOT NULL,
    category varchar(32) NOT NULL,
    processing_status varchar(32) NOT NULL,
    payment_status varchar(63) NOT NULL,
    review_status varchar(63) NOT NULL,
    submitted_at timestamptz NOT NULL,
    effective_at timestamptz NOT NULL,
    completed_at timestamptz,
    corrects uuid,
    actor_id varchar(255) NOT NULL,
    idempotency_key varchar(255) NOT NULL,
    rejection_reason text,
    document jsonb NOT NULL,
    sealed_bytes bytea,
    CONSTRAINT filing_pk PRIMARY KEY (id),
    CONSTRAINT filing_idempotency_key_uq UNIQUE (register_code, idempotency_key),
    CONSTRAINT filing_sequence_uq UNIQUE (register_code, sequence)
);

CREATE INDEX filing_processing_status_ix ON registry.filing (processing_status);

CREATE INDEX filing_completed_at_ix ON registry.filing (completed_at);

CREATE TABLE registry.filing_salt (
    filing_id uuid NOT NULL,
    salt bytea NOT NULL,
    CONSTRAINT filing_salt_pk PRIMARY KEY (filing_id),
    CONSTRAINT filing_salt_filing_fk FOREIGN KEY (filing_id)
    REFERENCES registry.filing (id) ON DELETE CASCADE
);

CREATE TABLE registry.idempotency_record (
    operation varchar(32) NOT NULL,
    scope varchar(255) NOT NULL,
    idempotency_key varchar(255) NOT NULL,
    request_digest varchar(64) NOT NULL,
    target_id varchar(255) NOT NULL,
    done boolean NOT NULL,
    reserved_at timestamptz NOT NULL,
    finished_at timestamptz,
    CONSTRAINT idempotency_record_pk PRIMARY KEY (operation, scope, idempotency_key)
);
