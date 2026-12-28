// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.fpsot.psc.registry.model.AuthorityKind;
import org.fpsot.psc.registry.model.DeadlineStatus;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingAuthority;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RowKind;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

/**
 * Tests the event payloads against the published schemas of their types (TST-043, REG-102, REG-103).
 *
 * <p>
 * The samples are the events of filing 02 of the pleasure craft fixture. A compile-time guard against personal data is
 * impossible, so the test also shows that the schema refuses a party id.
 */
class EventSchemaTest {

    private static final String FILING_02 = "019a1b2c-3d4e-7f05-8a05-000000000502";
    private static final String REGISTER = "pleasure-craft-licenses";

    private static final ObjectMapper JSON = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .addModule(new CodeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .serializationInclusion(JsonInclude.Include.NON_EMPTY)
            .build();

    @Test
    void filingRecordedOfFiling02MatchesItsSchemaAndTheFixture() {
        JsonNode data = serialize(filingRecorded02());

        assertEquals(Set.of(), validate(FilingRecordedEvent.TYPE, data));
        assertEquals(fixtureEvent("filing-recorded.json").get("data"), data);
    }

    @Test
    void stateChangedOfFiling02MatchesItsSchemaAndTheFixture() {
        JsonNode data = serialize(stateChanged02());

        assertEquals(Set.of(), validate(StateChangedEvent.TYPE, data));
        assertEquals(fixtureEvent("state-changed.json").get("data"), data);
    }

    @Test
    void aPartyIdIsRefusedByBothSchemas() {
        ObjectNode recorded = (ObjectNode) serialize(filingRecorded02());
        recorded.put("partyId", "019a1b2c-3d4e-7f01-8a01-000000000102");
        ObjectNode changed = (ObjectNode) serialize(stateChanged02());
        changed.put("partyId", "019a1b2c-3d4e-7f01-8a01-000000000102");

        assertFalse(validate(FilingRecordedEvent.TYPE, recorded).isEmpty());
        assertFalse(validate(StateChangedEvent.TYPE, changed).isEmpty());
    }

    @Test
    void anIdentifierValueInARowIsRefused() {
        ObjectNode changed = (ObjectNode) serialize(stateChanged02());
        ((ObjectNode) changed.get("rows").get(0)).put("value", "EX 000001");

        assertFalse(validate(StateChangedEvent.TYPE, changed).isEmpty());
    }

    @Test
    void theEnvelopeCarriesTheCloudEventsAttributes() {
        Instant time = Instant.parse("2026-06-26T15:00:00Z");
        CloudEventEnvelope envelope = CloudEventEnvelope.of(filingRecorded02(), "019a1b2c-3d4e-7f10-8a10-000000001001",
                time, "/v1/filings");
        JsonNode fixture = fixtureEvent("filing-recorded.json");
        JsonNode json = serialize(envelope);

        assertEquals("1.0", envelope.specversion());
        assertEquals("application/json", envelope.datacontenttype());
        // Every attribute of the fixture, the source included, and nothing more.
        assertEquals(fixture, json);
    }

    @Test
    void theStateChangedEnvelopeMatchesTheFixture() {
        CloudEventEnvelope envelope = CloudEventEnvelope.of(stateChanged02(), "019a1b2c-3d4e-7f10-8a10-000000001002",
                Instant.parse("2026-06-26T15:00:00Z"), "/v1/filings");

        assertEquals(fixtureEvent("state-changed.json"), serialize(envelope));
    }

    @Test
    void anEnvelopeNeedsASource() {
        assertThrows(IllegalArgumentException.class,
                () -> CloudEventEnvelope.of(stateChanged02(), "1", Instant.parse("2026-06-26T15:00:00Z"), " "));
    }

    @Test
    void theTypeLiteralsAreTheOnesOfTheSpecification() {
        assertEquals("org.fpsot.registry.filing.recorded", FilingRecordedEvent.TYPE);
        assertEquals("org.fpsot.registry.state.changed", StateChangedEvent.TYPE);
        assertEquals("org.fpsot.registry.filing.recorded", filingRecorded02().type());
        assertEquals("org.fpsot.registry.state.changed", stateChanged02().type());
    }

    @Test
    void eachTypeNamesItsSchemaResource() {
        for (RegistryEvent event : List.of(filingRecorded02(), stateChanged02())) {
            JsonNode schema = read(event.schemaResource());
            assertEquals(event.type(), schema.get("title").asText());
            assertEquals(event.dataSchema(), schema.get("$id").asText());
        }
    }

    @Test
    void aFilingThatIsNotFinalHasNoRecordedEvent() {
        assertThrows(IllegalArgumentException.class, () -> new FilingRecordedEvent(FILING_02, REGISTER,
                "ownership-transfer", FilingCategory.CHANGE, 2, ProcessingStatus.RECEIVED, null, null, null,
                Instant.parse("2026-06-25T15:00:00Z"), Instant.parse("2026-06-10T16:00:00Z"),
                Instant.parse("2026-06-26T15:00:00Z"), null, null));
    }

    @Test
    void aStateChangeNeedsARow() {
        assertThrows(IllegalArgumentException.class,
                () -> new StateChangedEvent(FILING_02, REGISTER, 2, Instant.parse("2026-06-10T16:00:00Z"), List.of()));
    }

    @Test
    void theRecordedEventOfAFilingKeepsNoPartyId() {
        Filing filing = new Filing(FILING_02, null, null, null, REGISTER, "ownership-transfer", FilingCategory.CHANGE, 2L,
                null, Instant.parse("2026-06-25T15:00:00Z"), Instant.parse("2026-06-10T16:00:00Z"),
                Instant.parse("2026-06-26T15:00:00Z"), ProcessingStatus.COMPLETED, "paid", "approved", "acct-3e90b5",
                "019a1b2c-3d4e-7f01-8a01-000000000102", new FilingAuthority(AuthorityKind.OWN_BEHALF, null, null, null),
                null, "sale", DeadlineStatus.MET, null, null, null, null, null, null, null, null, null, null, null, null);

        FilingRecordedEvent event = FilingRecordedEvent.from(filing);

        assertEquals(filingRecorded02(), event);
        assertFalse(serialize(event).toString().contains("000000000102"));
    }

    private static FilingRecordedEvent filingRecorded02() {
        return new FilingRecordedEvent(FILING_02, REGISTER, "ownership-transfer", FilingCategory.CHANGE, 2,
                ProcessingStatus.COMPLETED, "paid", "approved", DeadlineStatus.MET, Instant.parse("2026-06-25T15:00:00Z"),
                Instant.parse("2026-06-10T16:00:00Z"), Instant.parse("2026-06-26T15:00:00Z"), null, null);
    }

    private static StateChangedEvent stateChanged02() {
        return new StateChangedEvent(FILING_02, REGISTER, 2, Instant.parse("2026-06-10T16:00:00Z"), List.of(
                new RowChange(RowKind.OWNER_GROUP, "019a1b2c-3d4e-7f03-8a03-000000000301", RowChange.Change.ENDED),
                new RowChange(RowKind.ENTITLEMENT, "019a1b2c-3d4e-7f04-8a04-000000000401", RowChange.Change.ENDED),
                new RowChange(RowKind.OWNER_GROUP, "019a1b2c-3d4e-7f03-8a03-000000000302", RowChange.Change.OPENED),
                new RowChange(RowKind.ENTITLEMENT, "019a1b2c-3d4e-7f04-8a04-000000000401", RowChange.Change.OPENED)));
    }

    /** Writes a value as JSON text and reads it back, as a consumer of the event would see it. */
    private static JsonNode serialize(Object value) {
        try {
            return JSON.readTree(JSON.writeValueAsString(value));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Set<ValidationMessage> validate(String type, JsonNode data) {
        try (InputStream in = open(RegistryEvent.schemaResourceOf(type))) {
            JsonSchema schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012).getSchema(in);
            return schema.validate(data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static JsonNode fixtureEvent(String name) {
        return read("fixtures/pleasure-craft/events/" + name);
    }

    private static JsonNode read(String resource) {
        try (InputStream in = open(resource)) {
            return JSON.readTree(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static InputStream open(String resource) {
        InputStream in = EventSchemaTest.class.getClassLoader().getResourceAsStream(resource);
        return Objects.requireNonNull(in, () -> "no resource " + resource);
    }

    /** Writes each enumeration of the model and of the events by its permissible value, through its code method. */
    private static final class CodeModule extends SimpleModule {

        private static final long serialVersionUID = 1L;

        CodeModule() {
            setSerializerModifier(new BeanSerializerModifier() {
                private static final long serialVersionUID = 1L;

                @Override
                public JsonSerializer<?> modifyEnumSerializer(SerializationConfig config, JavaType valueType,
                        BeanDescription beanDesc, JsonSerializer<?> serializer) {
                    try {
                        Method code = valueType.getRawClass().getMethod("code");
                        return new JsonSerializer<Object>() {
                            @Override
                            public void serialize(Object value, JsonGenerator gen, SerializerProvider provider)
                                    throws IOException {
                                try {
                                    gen.writeString((String) code.invoke(value));
                                } catch (ReflectiveOperationException e) {
                                    throw new IOException(e);
                                }
                            }
                        };
                    } catch (NoSuchMethodException e) {
                        return serializer;
                    }
                }
            });
        }
    }
}
