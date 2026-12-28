-- SPDX-License-Identifier: Apache-2.0
-- The periods of the notice capability and the number of filings that each one counted.
SET lock_timeout = '5s';

CREATE TABLE notice.notice_period (
    id bigint GENERATED ALWAYS AS IDENTITY,
    register_code varchar(255) NOT NULL,
    period_from timestamptz NOT NULL,
    period_to timestamptz NOT NULL,
    filing_count integer NOT NULL,
    counted_at timestamptz NOT NULL,
    CONSTRAINT notice_period_pk PRIMARY KEY (id)
);
