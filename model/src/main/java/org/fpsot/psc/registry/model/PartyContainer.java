// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code PartyContainer} of the party model, version 0.1.2.
 *
 * @param persons the slot {@code persons}, of LinkML class {@code Person}, a list that is never null
 * @param organizations the slot {@code organizations}, of LinkML class {@code Organization}, a list that is never null
 * @param partyRoles the slot {@code partyRoles}, of LinkML class {@code PartyRole}, a list that is never null
 * @param partyRelationships the slot {@code partyRelationships}, of LinkML class {@code PartyRelationship}, a list that is
 *        never null
 * @param postalAddresses the slot {@code postalAddresses}, of LinkML class {@code PostalAddress}, a list that is never null
 * @param telephoneNumbers the slot {@code telephoneNumbers}, of LinkML class {@code TelephoneNumber}, a list that is never null
 * @param telephoneShortCodes the slot {@code telephoneShortCodes}, of LinkML class {@code TelephoneShortCode}, a list that is
 *        never null
 * @param emailAddresses the slot {@code emailAddresses}, of LinkML class {@code EmailAddress}, a list that is never null
 * @param partyContactMechanisms the slot {@code partyContactMechanisms}, of LinkML class {@code PartyContactMechanism}, a list
 *        that is never null
 * @param partyIdentifications the slot {@code partyIdentifications}, of LinkML class {@code PartyIdentification}, a list that
 *        is never null
 * @param partyClassifications the slot {@code partyClassifications}, of LinkML class {@code PartyClassification}, a list that
 *        is never null
 */
public record PartyContainer(List<Person> persons, List<Organization> organizations, List<PartyRole> partyRoles,
        List<PartyRelationship> partyRelationships, List<PostalAddress> postalAddresses, List<TelephoneNumber> telephoneNumbers,
        List<TelephoneShortCode> telephoneShortCodes, List<EmailAddress> emailAddresses,
        List<PartyContactMechanism> partyContactMechanisms, List<PartyIdentification> partyIdentifications,
        List<PartyClassification> partyClassifications) {

    /**
     * Creates the record; a missing list becomes an empty list.
     */
    public PartyContainer {
        persons = persons == null ? List.of() : List.copyOf(persons);
        organizations = organizations == null ? List.of() : List.copyOf(organizations);
        partyRoles = partyRoles == null ? List.of() : List.copyOf(partyRoles);
        partyRelationships = partyRelationships == null ? List.of() : List.copyOf(partyRelationships);
        postalAddresses = postalAddresses == null ? List.of() : List.copyOf(postalAddresses);
        telephoneNumbers = telephoneNumbers == null ? List.of() : List.copyOf(telephoneNumbers);
        telephoneShortCodes = telephoneShortCodes == null ? List.of() : List.copyOf(telephoneShortCodes);
        emailAddresses = emailAddresses == null ? List.of() : List.copyOf(emailAddresses);
        partyContactMechanisms = partyContactMechanisms == null ? List.of() : List.copyOf(partyContactMechanisms);
        partyIdentifications = partyIdentifications == null ? List.of() : List.copyOf(partyIdentifications);
        partyClassifications = partyClassifications == null ? List.of() : List.copyOf(partyClassifications);
    }
}
