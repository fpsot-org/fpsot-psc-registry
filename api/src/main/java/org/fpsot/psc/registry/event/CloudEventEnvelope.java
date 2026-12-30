// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.event;

import java.time.Instant;
import java.util.Objects;

/**
 * A registry event in the structured JSON format of CloudEvents 1.0 (API-100, API-101).
 *
 * <p>
 * The component names are the CloudEvents attribute names, so a JSON mapper writes the envelope as is. The subject is
 * the filing id and the data schema is the {@code $id} of the schema of the type. The runtime builds the source as
 * {@code <base path>/v1/filings}, such as {@code /registry/v1/filings}; the fixtures of the specification use
 * {@code /v1/filings}.
 *
 * @param specversion the CloudEvents version, always {@value #SPEC_VERSION}
 * @param id a new identifier of the event; a consumer drops a second event with the same source and id (API-104)
 * @param source the producer, the path of the collection of filings
 * @param type the event type
 * @param subject the id of the filing
 * @param time when the event happened
 * @param datacontenttype the media type of the data, always {@value #DATA_CONTENT_TYPE}
 * @param dataschema the {@code $id} of the schema of the data
 * @param data the event data
 */
public record CloudEventEnvelope(String specversion, String id, String source, String type, String subject, Instant time,
        String datacontenttype, String dataschema, RegistryEvent data) {

    /** The CloudEvents version. */
    public static final String SPEC_VERSION = "1.0";

    /** The media type of the data. */
    public static final String DATA_CONTENT_TYPE = "application/json";

    /**
     * Creates the envelope: a missing attribute, or a type, subject or data schema that disagrees with the data, is
     * rejected.
     */
    public CloudEventEnvelope {
        if (!SPEC_VERSION.equals(specversion)) {
            throw new IllegalArgumentException("specversion must be " + SPEC_VERSION + ": " + specversion);
        }
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        Objects.requireNonNull(source, "source");
        if (source.isBlank()) {
            throw new IllegalArgumentException("source must not be blank");
        }
        Objects.requireNonNull(time, "time");
        if (!DATA_CONTENT_TYPE.equals(datacontenttype)) {
            throw new IllegalArgumentException("datacontenttype must be " + DATA_CONTENT_TYPE + ": " + datacontenttype);
        }
        Objects.requireNonNull(data, "data");
        if (!data.type().equals(type)) {
            throw new IllegalArgumentException("type must be " + data.type() + ": " + type);
        }
        if (!data.filingId().equals(subject)) {
            throw new IllegalArgumentException("subject must be the filing id " + data.filingId() + ": " + subject);
        }
        if (!data.dataSchema().equals(dataschema)) {
            throw new IllegalArgumentException("dataschema must be " + data.dataSchema() + ": " + dataschema);
        }
    }

    /**
     * Wraps event data in an envelope with the fixed attributes of the registry.
     *
     * @param data the event data
     * @param id a new identifier of the event, such as a UUIDv7
     * @param time when the event happened, normally the completion instant of the filing
     * @param source the producer, {@code <base path>/v1/filings}
     * @return the envelope
     */
    public static CloudEventEnvelope of(RegistryEvent data, String id, Instant time, String source) {
        Objects.requireNonNull(data, "data");
        return new CloudEventEnvelope(SPEC_VERSION, id, source, data.type(), data.filingId(), time, DATA_CONTENT_TYPE,
                data.dataSchema(), data);
    }
}
