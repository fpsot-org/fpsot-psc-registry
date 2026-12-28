// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.Extensions;
import org.fpsot.psc.registry.model.MultilingualText;
import org.fpsot.psc.registry.model.PleasureCraft;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.DeserializationConfig;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.deser.BeanDeserializerModifier;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * Reads and writes the bodies of the registry API, after the serialization contract of the registry.
 *
 * <p>
 * Enumerations are their {@code code()}. Instants are ISO-8601 timestamps in UTC. A {@code null} member and an empty
 * list or set are left out. The extra members of {@link Extensions} and {@link MultilingualText} sit beside the
 * declared ones, and an {@link Asset} is read as the class of its {@code assetKind}. The mapper is private to the
 * client, so the client changes nothing in the JSON mapper that an assembly shares.
 *
 * <p>
 * The reader ignores a member it does not know, so that a newer server stays readable.
 */
final class ClientJson {

    /** The asset kinds that the client reads; the registry knows the same kinds. */
    private static final Map<String, Class<? extends Asset>> ASSET_KINDS = Map.of("pleasure-craft",
            PleasureCraft.class);

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .addModule(new ModelModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS)
            .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            // A null member of a record is left out; the null value of a map is kept.
            .defaultPropertyInclusion(JsonInclude.Value.construct(JsonInclude.Include.NON_NULL,
                    JsonInclude.Include.ALWAYS))
            .withConfigOverride(List.class, ClientJson::nonEmpty)
            .withConfigOverride(Set.class, ClientJson::nonEmpty)
            .withConfigOverride(Collection.class, ClientJson::nonEmpty)
            .build();

    private ClientJson() {
    }

    private static void nonEmpty(com.fasterxml.jackson.databind.cfg.MutableConfigOverride o) {
        o.setInclude(JsonInclude.Value.construct(JsonInclude.Include.NON_EMPTY, JsonInclude.Include.NON_EMPTY));
    }

    /**
     * Writes a value as compact JSON in UTF-8.
     *
     * @param value a record, a map or a list
     * @return the bytes
     */
    static byte[] write(Object value) {
        try {
            return MAPPER.writeValueAsBytes(value);
        } catch (IOException e) {
            throw new IllegalArgumentException("cannot write " + value.getClass().getSimpleName() + " as JSON", e);
        }
    }

    /**
     * Reads a value.
     *
     * @param json the bytes of a body
     * @param type the class of the value
     * @param <T> the type of the value
     * @return the value
     */
    static <T> T read(byte[] json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (IOException e) {
            throw new RegistryUnavailableException(0, "the registry answered a " + type.getSimpleName()
                    + " that cannot be read: " + e.getMessage(), e);
        }
    }

    /**
     * Reads a list of values.
     *
     * @param json the bytes of a body
     * @param type the list type
     * @param <T> the type of the list
     * @return the list
     */
    static <T> T read(byte[] json, TypeReference<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (IOException e) {
            throw new RegistryUnavailableException(0, "the registry answered a list that cannot be read: "
                    + e.getMessage(), e);
        }
    }

    /**
     * Reads a JSON tree, or an empty object when the bytes are not JSON.
     *
     * @param json the bytes of a body, possibly empty
     * @return the tree
     */
    static JsonNode tree(byte[] json) {
        if (json == null || json.length == 0) {
            return MAPPER.createObjectNode();
        }
        try {
            return MAPPER.readTree(json);
        } catch (IOException e) {
            return MAPPER.createObjectNode();
        }
    }

    /** The model types that need more than the defaults of Jackson. */
    private static final class ModelModule extends SimpleModule {

        private static final long serialVersionUID = 1L;

        ModelModule() {
            super("fpsot-registry-client-model");
            addSerializer(Extensions.class, new ExtensionsSerializer());
            addDeserializer(Extensions.class, new ExtensionsDeserializer());
            addSerializer(MultilingualText.class, new TextSerializer());
            addDeserializer(MultilingualText.class, new TextDeserializer());
            addDeserializer(Asset.class, new AssetDeserializer());
            setSerializerModifier(new BeanSerializerModifier() {
                private static final long serialVersionUID = 1L;

                @Override
                public JsonSerializer<?> modifyEnumSerializer(SerializationConfig config, JavaType valueType,
                        BeanDescription beanDesc, JsonSerializer<?> serializer) {
                    Method code = method(valueType.getRawClass(), "code");
                    return code == null ? serializer : new CodeSerializer(code);
                }
            });
            setDeserializerModifier(new BeanDeserializerModifier() {
                private static final long serialVersionUID = 1L;

                @Override
                public JsonDeserializer<?> modifyEnumDeserializer(DeserializationConfig config, JavaType type,
                        BeanDescription beanDesc, JsonDeserializer<?> deserializer) {
                    Method fromCode = method(type.getRawClass(), "fromCode", String.class);
                    return fromCode == null ? deserializer : new CodeDeserializer(fromCode);
                }
            });
        }

        private static Method method(Class<?> type, String name, Class<?>... parameters) {
            try {
                return type.getMethod(name, parameters);
            } catch (NoSuchMethodException e) {
                return null;
            }
        }
    }

    private static final class CodeSerializer extends JsonSerializer<Object> {
        private final Method code;

        CodeSerializer(Method code) {
            this.code = code;
        }

        @Override
        public void serialize(Object value, JsonGenerator gen, SerializerProvider provider) throws IOException {
            try {
                gen.writeString((String) code.invoke(value));
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new IOException("cannot read the code of " + value, e);
            }
        }
    }

    private static final class CodeDeserializer extends JsonDeserializer<Object> {
        private final Method fromCode;

        CodeDeserializer(Method fromCode) {
            this.fromCode = fromCode;
        }

        @Override
        public Object deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String text = p.getValueAsString();
            try {
                return fromCode.invoke(null, text);
            } catch (InvocationTargetException e) {
                return ctxt.handleWeirdStringValue(fromCode.getDeclaringClass(), text, "%s",
                        e.getCause().getMessage());
            } catch (IllegalAccessException e) {
                throw new IOException("cannot read the code " + text, e);
            }
        }
    }

    private static final class ExtensionsSerializer extends JsonSerializer<Extensions> {
        @Override
        public void serialize(Extensions value, JsonGenerator gen, SerializerProvider provider) throws IOException {
            provider.defaultSerializeValue(value.extra(), gen);
        }
    }

    private static final class ExtensionsDeserializer extends JsonDeserializer<Extensions> {
        @Override
        public Extensions deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            Map<String, Object> extra = ctxt.readValue(p,
                    ctxt.getTypeFactory().constructType(new TypeReference<LinkedHashMap<String, Object>>() {
                    }));
            return new Extensions(extra);
        }
    }

    private static final class TextSerializer extends JsonSerializer<MultilingualText> {
        @Override
        public void serialize(MultilingualText value, JsonGenerator gen, SerializerProvider provider)
                throws IOException {
            Map<String, String> all = new LinkedHashMap<>();
            all.put("en", value.en());
            all.put("fr", value.fr());
            all.putAll(value.extra());
            provider.defaultSerializeValue(all, gen);
        }
    }

    private static final class TextDeserializer extends JsonDeserializer<MultilingualText> {
        @Override
        public MultilingualText deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            Map<String, String> all = ctxt.readValue(p,
                    ctxt.getTypeFactory().constructType(new TypeReference<LinkedHashMap<String, String>>() {
                    }));
            String en = all.remove("en");
            String fr = all.remove("fr");
            if (en == null || fr == null) {
                return ctxt.reportInputMismatch(MultilingualText.class, "a multilingual text needs en and fr");
            }
            return new MultilingualText(en, fr, all);
        }
    }

    private static final class AssetDeserializer extends JsonDeserializer<Asset> {
        @Override
        public Asset deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            ObjectNode node = p.readValueAsTree();
            String kind = node.path("assetKind").asText(null);
            Class<? extends Asset> type = kind == null ? null : ASSET_KINDS.get(kind);
            if (type == null) {
                return ctxt.reportInputMismatch(Asset.class, "the client knows no asset kind %s", kind);
            }
            return ctxt.readTreeAsValue(node, type);
        }
    }
}
