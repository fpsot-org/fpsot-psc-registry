// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app.steps;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import org.fpsot.psc.registry.app.FixtureRegister;
import org.fpsot.psc.registry.app.Registry;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Soit;
import io.restassured.path.json.JsonPath;

/**
 * The steps of the pleasure craft scenarios of the registry specification, in English and in French (TST-035). Each
 * step reads the launched assembly through its API, after the six filings of the fixture are filed once at their own
 * instants.
 */
public class RegisterSteps {

    private Map<String, Object> filing;
    private JsonPath snapshot;
    private List<Map<String, Object>> chain;

    @Given("the register {string} under the profile {string} at version {string}")
    @Soit("le registre {string} selon le profil {string} à la version {string}")
    public void theRegister(String register, String profile, String version) {
        assertEquals(Registry.REGISTER, register);
        String yaml = Registry.resource("fpsot/registry/profiles/" + profile + ".yaml");
        assertTrue(yaml.contains("version: " + version) || yaml.contains("version: \"" + version + "\""),
                "profile " + profile + " at " + version);
        assertTrue(yaml.contains("code: " + register), "profile " + profile + " declares " + register);
        FixtureRegister.load();
        chain = Registry.register("chain").then().statusCode(200).extract().jsonPath().getList("$");
    }

    @Given("the filing {string} with the cause {string} effective {string} and submitted {string}")
    @Soit("la déclaration {string} pour la cause {string} avec effet le {string}, reçue le {string}")
    public void theTransfer(String type, String cause, String effective, String submitted) {
        theFiling(type, effective);
        assertEquals(cause, filing.get("transferCause"));
        assertEquals(submitted, filing.get("submittedAt"));
    }

    @Given("the filing {string} effective {string}")
    @Soit("la déclaration {string} avec effet le {string}")
    public void theFiling(String type, String effective) {
        filing = lastOfType(type);
        assertEquals(effective, filing.get("effectiveAt"));
    }

    @When("the register completes the filing at {string}")
    @Quand("le registre achève la déclaration le {string}")
    public void completesAt(String completed) {
        assertEquals("completed", filing.get("processingStatus"));
        assertEquals(completed, filing.get("completedAt"));
    }

    @Then("the deadline status of the filing is {string}")
    @Alors("le statut du délai de la déclaration est {string}")
    public void deadlineStatus(String status) {
        assertEquals(status, filing.get("deadlineStatus"));
    }

    @Then("as of {string} recorded at {string} the owner group {string} holds the whole craft")
    @Alors("au {string}, tel qu’enregistré au {string}, le groupe de propriétaires {string} détient toute l’embarcation")
    public void ownerGroupHoldsTheWhole(String validAt, String recordedAt, String group) {
        replays(validAt, recordedAt);
        Map<String, Object> g = row("ownerGroups", group);
        Map<?, ?> interest = (Map<?, ?>) g.get("interest");
        assertEquals(interest.get("numerator"), interest.get("denominator"));
    }

    @Then("the license {string} is valid from {string} to {string}")
    @Alors("le permis {string} est valide du {string} au {string}")
    public void licenseValidity(String number, String start, String end) {
        Map<?, ?> validity = (Map<?, ?>) license(number).get("validity");
        assertEquals(start, validity.get("start"));
        assertEquals(end, validity.get("end"));
    }

    @Then("as of {string} recorded at {string} the license {string} is valid from {string} to {string}")
    @Alors("au {string}, tel qu’enregistré au {string}, le permis {string} est valide du {string} au {string}")
    public void licenseValidityAsOf(String validAt, String recordedAt, String number, String start, String end) {
        replays(validAt, recordedAt);
        licenseValidity(number, start, end);
    }

    @Then("the state of the license is {string}")
    @Alors("l’état du permis est {string}")
    public void licenseState(String state) {
        assertEquals(state, license("EX 000001").get("state"));
    }

    @Given("the last filing {string} of the license ends its validity on {string}")
    @Soit("la dernière déclaration {string} du permis fixe la fin de sa validité au {string}")
    public void lastFilingEnds(String type, String end) {
        filing = lastOfType(type);
        Map<?, ?> opens = (Map<?, ?>) ((Map<?, ?>) filing.get("changes")).get("opens");
        Map<?, ?> entitlement = (Map<?, ?>) ((List<?>) opens.get("entitlements")).get(0);
        assertEquals(end, ((Map<?, ?>) entitlement.get("validity")).get("end"));
    }

    @When("the register replays its filings as of {string} recorded at {string}")
    @Quand("le registre rejoue ses déclarations au {string}, tel qu’enregistré au {string}")
    public void replays(String validAt, String recordedAt) {
        snapshot = Registry.register("snapshot?validAt=" + validAt + "&recordedAt=" + recordedAt).then()
                .statusCode(200).extract().jsonPath();
    }

    @Then("the last filing sequence of the snapshot is {int}")
    @Alors("le dernier numéro d’ordre de l’instantané est {int}")
    public void lastSequence(int sequence) {
        assertEquals(sequence, snapshot.getInt("lastFilingSequence"));
    }

    @Given("the filing {string} that corrects sequence {int}, completed at {string}")
    @Soit("la déclaration {string} qui corrige le numéro d’ordre {int}, achevée le {string}")
    public void theCorrection(String type, int sequence, String completed) {
        filing = lastOfType(type);
        assertEquals(idOf(sequence), filing.get("corrects"));
        assertEquals(completed, filing.get("completedAt"));
    }

    @Then("the hull serial number of the craft is {string}")
    @Alors("le numéro de série de la coque de l’embarcation est {string}")
    public void hullSerial(String serial) {
        Map<?, ?> asset = (Map<?, ?>) snapshot.getList("assets").get(0);
        Map<?, ?> identifier = (Map<?, ?>) ((List<?>) asset.get("identifiers")).get(0);
        assertEquals("hull-serial-number", identifier.get("scheme"));
        assertEquals(serial, identifier.get("value"));
    }

    @Then("the owner group {string} was created by the correction and ended by sequence {int}")
    @Alors("le groupe de propriétaires {string} vient de la correction et le numéro d’ordre {int} y met fin")
    public void groupHistory(String group, int sequence) {
        Map<String, Object> g = row("ownerGroups", group);
        assertEquals(filing.get("id"), g.get("createdByFiling"));
        assertEquals(idOf(sequence), g.get("endedByFiling"));
    }

    @Given("the filing {string} that destroys sequences {int} and {int}, completed at {string}")
    @Soit("la déclaration {string} qui détruit les numéros d’ordre {int} et {int}, achevée le {string}")
    public void theDestruction(String type, int first, int second, String completed) {
        filing = lastOfType(type);
        assertEquals(List.of(idOf(first), idOf(second)), filing.get("destroys"));
        assertEquals(completed, filing.get("completedAt"));
    }

    @When("a verifier checks the light chain from sequence {int} to sequence {int} against the log series of the register")
    @Quand("une personne qui vérifie contrôle la chaîne légère du numéro d’ordre {int} au numéro d’ordre {int}, selon la série de journal du registre")
    public void verifiesTheChain(int from, int to) {
        assertEquals(to - from + 1, chain.size());
        List<String> commitments = new ArrayList<>();
        for (int s = from; s <= to; s++) {
            Map<String, Object> entry = chain.get(s - 1);
            assertEquals(s, ((Number) entry.get("sequence")).intValue());
            commitments.add((String) entry.get("commitment"));
            JsonPath f = Registry.filing((String) entry.get("filingId")).then().statusCode(200).extract().jsonPath();
            String previous = f.getString("previousCommitment");
            if (s == 1) {
                assertNull(previous);
            } else {
                assertEquals(commitments.get(s - 2), previous, "link of sequence " + s);
            }
        }
        List<String> leaves = new ArrayList<>();
        for (String year : new String[] { "2026", "2031" }) {
            JsonPath shard = Registry.register("log/" + year).then().statusCode(200).extract().jsonPath();
            List<String> shardLeaves = shard.getList("leaves");
            List<Map<String, Object>> checkpoints = shard.getList("checkpoints");
            Map<String, Object> newest = checkpoints.get(checkpoints.size() - 1);
            assertEquals(shardLeaves.size(), ((Number) newest.get("treeSize")).intValue());
            assertEquals(newest.get("rootHash"), HexFormat.of().formatHex(merkleRoot(shardLeaves)));
            leaves.addAll(shardLeaves);
        }
        assertEquals(commitments, leaves);
    }

    @Then("the content and the salt of sequences {int} and {int} are gone and their tombstones keep their commitments")
    @Alors("le contenu et le sel des numéros d’ordre {int} et {int} ont disparu et leurs traces de destruction gardent leurs condensés salés")
    public void contentAndSaltGone(int first, int second) {
        Map<?, ?> salts = given().get("/registry/test/salts").then().statusCode(200).extract().jsonPath().getMap("$");
        for (int s : new int[] { first, second }) {
            JsonPath t = Registry.filing(idOf(s)).then().statusCode(200).extract().jsonPath();
            assertNotNull(t.getString("destroyedByFiling"), "sequence " + s + " is a tombstone");
            assertEquals(chain.get(s - 1).get("commitment"), t.getString("commitment"));
            assertFalse(salts.containsKey(idOf(s)), "the salt of sequence " + s + " is gone");
            assertNull(t.get("changes"));
        }
    }

    @Then("the previous commitment of sequence {int} equals the commitment in the tombstone")
    @Alors("le condensé salé précédent du numéro d’ordre {int} égale le condensé salé de la trace de destruction")
    public void previousCommitmentIsTheTombstone(int sequence) {
        String previous = Registry.filing(idOf(sequence)).then().statusCode(200).extract().path("previousCommitment");
        String tombstone = Registry.filing(idOf(sequence - 1)).then().statusCode(200).extract().path("commitment");
        assertEquals(tombstone, previous);
    }

    @Then("as of {string} recorded at {string} the craft shows as a destroyed row")
    @Alors("au {string}, tel qu’enregistré au {string}, l’embarcation figure comme ligne détruite")
    public void craftDestroyed(String validAt, String recordedAt) {
        replays(validAt, recordedAt);
        List<Map<String, Object>> destroyed = snapshot.getList("destroyedRows");
        assertTrue(destroyed.stream().anyMatch(r -> "asset".equals(r.get("kind"))), String.valueOf(destroyed));
        assertTrue(snapshot.getList("assets") == null || snapshot.getList("assets").isEmpty());
    }

    private Map<String, Object> lastOfType(String type) {
        Map<String, Object> found = null;
        for (Map<String, Object> entry : chain) {
            Map<String, Object> f = Registry.filing((String) entry.get("filingId")).then().statusCode(200).extract()
                    .jsonPath().getMap("$");
            if (type.equals(f.get("filingType")) && !f.containsKey("destroyedByFiling")) {
                found = f;
            }
        }
        assertNotNull(found, "a filing of type " + type);
        return found;
    }

    private String idOf(int sequence) {
        return (String) chain.get(sequence - 1).get("filingId");
    }

    private Map<String, Object> row(String list, String id) {
        List<Map<String, Object>> rows = snapshot.getList(list);
        return rows.stream().filter(r -> id.equals(r.get("id"))).findFirst()
                .orElseThrow(() -> new AssertionError("no row " + id + " in " + list));
    }

    private Map<String, Object> license(String number) {
        List<Map<String, Object>> rows = snapshot.getList("entitlements");
        return rows.stream().filter(r -> number.equals(((Map<?, ?>) r.get("number")).get("value"))).findFirst()
                .orElseThrow(() -> new AssertionError("no license " + number));
    }

    /** The root of an RFC 6962 Merkle tree over leaves given as hexadecimal hashes, as LOG-061 and the checker. */
    static byte[] merkleRoot(List<String> leaves) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            if (leaves.size() == 1) {
                sha.update((byte) 0);
                return sha.digest(HexFormat.of().parseHex(leaves.get(0)));
            }
            int k = 1;
            while (k * 2 < leaves.size()) {
                k *= 2;
            }
            byte[] left = merkleRoot(leaves.subList(0, k));
            byte[] right = merkleRoot(leaves.subList(k, leaves.size()));
            sha.update((byte) 1);
            sha.update(left);
            return sha.digest(right);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
