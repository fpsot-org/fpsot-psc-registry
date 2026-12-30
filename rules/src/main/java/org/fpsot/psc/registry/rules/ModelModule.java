// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.Extensions;
import org.fpsot.psc.registry.model.MultilingualText;
import org.fpsot.psc.registry.model.kinds.AssetKinds;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.DeserializationConfig;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.deser.BeanDeserializerModifier;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;

/**
 * Reads and writes the records of the model module as the JSON of the specification.
 *
 * <p>
 * Enumerations use their permissible values, the extra members of {@link Extensions} and {@link MultilingualText} sit
 * beside the declared ones, and an {@link Asset} is read as the class of its {@code assetKind}.
 */
final class ModelModule extends SimpleModule {

    private static final long serialVersionUID = 1L;

    ModelModule() {
        super("fpsot-registry-model");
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
            Class<? extends Asset> type = AssetKinds.lookup(kind).orElse(null);
            if (type == null) {
                return ctxt.reportInputMismatch(Asset.class, "no class is registered for the asset kind %s", kind);
            }
            return ctxt.readTreeAsValue(node, type);
        }
    }
}
