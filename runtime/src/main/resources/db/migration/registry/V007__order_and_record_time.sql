-- SPDX-License-Identifier: Apache-2.0
-- The order of the outbox and the record time of the version tables.
-- The outbox gets a sequence of insertion: the relay publishes in that order, never by clock
-- (CAP-410). Each version table gets the end of its record time: a completion closes the
-- versions that it replaces and keeps them (REG-043).
SET lock_timeout = '5s';

ALTER TABLE registry.outbox_event ADD COLUMN seq bigint GENERATED ALWAYS AS IDENTITY;

ALTER TABLE registry.outbox_event ADD CONSTRAINT outbox_event_seq_uq UNIQUE (seq);

DROP INDEX registry.outbox_event_unpublished_ix;

CREATE INDEX outbox_event_unpublished_ix
ON registry.outbox_event (seq) WHERE published_at IS NULL;

ALTER TABLE registry.asset_version ADD COLUMN record_to timestamptz;

ALTER TABLE registry.owner_group_version ADD COLUMN record_to timestamptz;

ALTER TABLE registry.entitlement_version ADD COLUMN record_to timestamptz;

ALTER TABLE registry.encumbrance_version ADD COLUMN record_to timestamptz;

ALTER TABLE registry.destroyed_row ADD COLUMN record_to timestamptz;
