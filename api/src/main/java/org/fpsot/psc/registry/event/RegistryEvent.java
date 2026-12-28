// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.event;

/**
 * A business event of a register, with the data of one of the two published event types (REG-102).
 *
 * <p>
 * The data never holds a party id, a name, an address, an amount or the value of an identifier (REG-103). Each
 * permitted record carries exactly the properties that the schema of its type allows.
 */
public sealed interface RegistryEvent permits FilingRecordedEvent, StateChangedEvent {

    /**
     * Returns the CloudEvents type of the event.
     *
     * @return {@code org.fpsot.registry.filing.recorded} or {@code org.fpsot.registry.state.changed}
     */
    String type();

    /**
     * Returns the {@code $id} of the JSON Schema of the type, the value of the CloudEvents attribute
     * {@code dataschema}.
     *
     * @return the absolute URI of the schema
     */
    String dataSchema();

    /**
     * Returns the class-path resource that holds the JSON Schema of the type.
     *
     * @return a resource path without a leading slash
     */
    String schemaResource();

    /**
     * Returns the id of the filing that the event reports, the value of the CloudEvents attribute {@code subject}.
     *
     * @return the filing id
     */
    String filingId();

    /**
     * Returns the class-path resource of the schema of a type.
     *
     * @param type the CloudEvents type
     * @return a resource path without a leading slash
     */
    static String schemaResourceOf(String type) {
        return "org/fpsot/psc/registry/events/" + type + ".schema.json";
    }

    /**
     * Returns the {@code $id} of the schema of a type.
     *
     * @param type the CloudEvents type
     * @return the absolute URI of the schema
     */
    static String schemaIdOf(String type) {
        return "https://fpsot.org/schemas/registry/events/" + type + ".schema.json";
    }
}
