// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app.steps;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.fpsot.psc.registry.app.FixtureRegister;
import org.fpsot.psc.registry.app.Modes;
import org.fpsot.psc.registry.app.PostgresResource;
import org.fpsot.psc.registry.app.Registry;
import org.fpsot.psc.registry.app.RegistryServer;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Soit;

/**
 * The steps of the capability scenarios, in English and in French (TST-035). A scenario that the Quarkus build answers
 * reads the report of the extension test that proves it; the others call the launched assembly.
 */
public class CapabilitySteps {

    private static final Pattern TESTS = Pattern.compile("tests=\"(\\d+)\"");
    private static final Pattern BAD = Pattern.compile("(failures|errors|skipped)=\"(\\d+)\"");

    private String extensionTest;
    private int count = -1;
    private int expected = -1;
    private int status;
    private Map<String, String> runtimeProperties;
    private Map<String, String> bomProperties;

    @Given("the capability {string} at release {string} with the default {string} exposed as a {string}")
    @Soit("la capacité {string} à la version {string} avec la valeur par défaut {string} exposée comme {string}")
    public void theCapability(String capability, String release, String bean, String annotation) throws IOException {
        assertEquals("registry", capability);
        String pom = Files.readString(repository().resolve("pom.xml"));
        assertTrue(
                pom.contains("<version>" + release + "</version>")
                        || pom.contains("<version>" + release + "-SNAPSHOT</version>"),
                "release " + release + ", as the release or as its snapshot");
        assertEquals("@DefaultBean", annotation);
        Path source = repository().resolve("runtime/src/main/java/org/fpsot/psc/registry/runtime/" + bean + ".java");
        assertTrue(Files.exists(source), "the default " + bean + " exists");
        assertTrue(Files.readString(repository().resolve(
                "runtime/src/main/java/org/fpsot/psc/registry/runtime/RegistryProducers.java")).contains("@DefaultBean"));
    }

    @When("the extension test {string} declares a bean of the type {string}")
    @Quand("le test d’extension {string} déclare un bean du type {string}")
    public void theExtensionTest(String test, String type) throws IOException {
        extensionTest = test;
        Path source = repository().resolve("deployment/src/test/java/org/fpsot/psc/registry/deployment/" + test + ".java");
        assertTrue(Files.readString(source).contains(type), test + " concerns " + type);
    }

    @When("the extension test {string} builds an application with no provider of {string}")
    @Quand("le test d’extension {string} construit une application sans fournisseur de {string}")
    public void theExtensionTestWithoutProvider(String test, String type) throws IOException {
        extensionTest = test;
        Path processor = repository()
                .resolve("deployment/src/main/java/org/fpsot/psc/registry/deployment/RegistryProcessor.java");
        assertTrue(Files.readString(processor).contains("no " + type + " provider"), "the build names " + type);
        assertTrue(Files.exists(repository()
                .resolve("deployment/src/test/java/org/fpsot/psc/registry/deployment/" + test + ".java")));
    }

    @Then("the extension test {string} passed")
    @Alors("le test d’extension {string} a réussi")
    public void theExtensionTestPassed(String test) throws IOException {
        assertEquals(extensionTest, test);
        Path report = repository().resolve(
                "deployment/target/surefire-reports/TEST-org.fpsot.psc.registry.deployment." + test + ".xml");
        assertTrue(Files.exists(report), "run the deployment module first: " + report.getFileName());
        String head = Files.readString(report).lines().filter(l -> l.contains("<testsuite")).findFirst().orElseThrow();
        Matcher tests = TESTS.matcher(head);
        assertTrue(tests.find() && Integer.parseInt(tests.group(1)) > 0, head);
        Matcher bad = BAD.matcher(head);
        while (bad.find()) {
            assertEquals("0", bad.group(2), bad.group(1) + " in " + test);
        }
    }

    @Given("the capability {string} with the datasource {string} and the schema {string}")
    @Soit("la capacité {string} avec la source de données {string} et le schéma {string}")
    public void capabilityWithSchema(String capability, String datasource, String schema) throws IOException {
        String properties = Files.readString(repository().resolve("app/src/main/resources/application.properties"));
        assertTrue(properties.contains("quarkus.datasource." + datasource + ".db-kind=postgresql"));
        assertTrue(properties.contains("quarkus.flyway." + datasource + ".schemas=" + schema));
    }

    @Given("a second synthetic capability {string} with the datasource {string} and the schema {string}")
    @Soit("une deuxième capacité synthétique {string} avec la source de données {string} et le schéma {string}")
    public void secondCapability(String capability, String datasource, String schema) throws IOException {
        capabilityWithSchema(capability, datasource, schema);
    }

    @When("the reference assembly starts against the database {string}")
    @Quand("l’assemblage de référence démarre sur la base de données {string}")
    public void assemblyStarts(String database) throws SQLException {
        assertEquals(1, PostgresResource.count("pg_database WHERE datname = '" + database + "'"));
        given().baseUri("http://localhost").port(Registry.MANAGEMENT_PORT).get("/q/health/ready").then()
                .statusCode(200);
    }

    @Then("Flyway writes the history table {string} once in {string} and once in {string}")
    @Alors("Flyway écrit la table d’historique {string} une fois dans {string} et une fois dans {string}")
    public void twoHistories(String table, String first, String second) throws SQLException {
        assertEquals(2, PostgresResource.count("information_schema.tables WHERE table_name = '" + table
                + "' AND table_schema IN ('" + first + "', '" + second + "')"));
    }

    @Given("the resource {string} of {string} with the path {string}")
    @Soit("la ressource {string} de {string} avec le chemin {string}")
    public void theResource(String resource, String capability, String path) throws IOException {
        try (Stream<Path> files = Files.walk(repository())) {
            Path source = files.filter(p -> p.getFileName().toString().equals(resource + ".java")).findFirst()
                    .orElseThrow();
            assertTrue(Files.readString(source).contains("@Path(\"" + path + "\")"), resource + " at " + path);
        }
    }

    @When("the assembly sets {string} to {string}")
    @Quand("l’assemblage règle {string} à {string}")
    public void theAssemblySets(String key, String value) throws IOException {
        assertTrue(Files.readString(repository().resolve("app/src/main/resources/application.properties"))
                .contains(key + "=" + value));
    }

    @Then("the filings answer at {string} and the periods at {string}")
    @Alors("les déclarations répondent à {string} et les périodes à {string}")
    public void bothAnswer(String filings, String periods) {
        given().contentType("application/json").body("{}").post(filings).then().statusCode(400)
                .contentType("application/problem+json");
        given().get(periods).then().statusCode(200);
    }

    @Given("the build property {string} set to {string}")
    @Soit("la propriété de construction {string} réglée à {string}")
    public void theBuildProperty(String key, String value) {
        assertEquals("fpsot.registry.mode", key);
        assertEquals(value, Modes.remote() ? "remote" : "embedded");
    }

    @Given("the client configured by {string} as the address of the registry in another process")
    @Soit("le client configuré par {string} à l’adresse du registre dans un autre processus")
    public void theClient(String key) {
        assertEquals("quarkus.rest-client.registry.url", key);
        assertNotNull(RegistryServer.url(), "the registry runs in another process");
    }

    @When("the application calls the port {string} to count the filings from {string} to {string}")
    @Quand("l’application appelle le port {string} pour compter les déclarations du {string} au {string}")
    public void countThroughThePort(String port, String from, String to) {
        assertEquals("FilingService", port);
        if (Modes.embedded()) {
            FixtureRegister.load();
        }
        count = given().contentType("application/json").body("{\"from\":\"" + from + "\",\"to\":\"" + to + "\"}")
                .post("/notice/v1/periods").then().statusCode(201).extract().path("filingCount");
        expected = expectedCount(Instant.parse(from), Instant.parse(to));
    }

    @Then("the local adapter of {string} answers in the same process and the same schema {string}")
    @Alors("l’adaptateur local de {string} répond dans le même processus et le même schéma {string}")
    public void localAdapter(String module, String schema) throws SQLException {
        assertEquals("fpsot-psc-registry-runtime", module);
        assertEquals(expected, count);
        assertEquals(expected, PostgresResource.count(schema + ".filing WHERE completed_at >= '2026-05-01T00:00:00Z'"
                + " AND completed_at < '2026-09-01T00:00:00Z'") + PostgresResource.count(
                        schema
                                + ".tombstone WHERE completed_at >= '2026-05-01T00:00:00Z' AND completed_at < '2026-09-01T00:00:00Z'"));
    }

    @Then("the remote adapter of {string} answers with the count of the registry in the other process")
    @Alors("l’adaptateur distant de {string} répond avec le compte du registre de l’autre processus")
    public void remoteAdapter(String module) {
        assertEquals("fpsot-psc-registry-client", module);
        assertEquals(expected, count);
        assertTrue(count > 0);
    }

    @When("a client asks the assembly for {string}")
    @Quand("un client demande à l’assemblage {string}")
    public void asks(String path) {
        status = given().get(path).statusCode();
    }

    @Then("the assembly answers {int}, since it serves no route of the registry")
    @Alors("l’assemblage répond {int}, puisqu’il ne sert aucune route du registre")
    public void answers(int expectedStatus) {
        assertEquals(expectedStatus, status);
    }

    @Given("the module {string} with the property {string} set to {string}")
    @Soit("le module {string} avec la propriété {string} réglée à {string}")
    public void theModule(String artifactId, String property, String value) throws IOException {
        Map<String, String> props = properties(artifactId);
        assertEquals(value, props.get(property), artifactId + " " + property);
        if (artifactId.endsWith("-runtime")) {
            runtimeProperties = props;
        } else {
            bomProperties = props;
        }
    }

    @When("the release workflow reads the POM of every module")
    @Quand("le flux de travail de publication lit le POM de chaque module")
    public void readsEveryPom() throws IOException {
        try (Stream<Path> poms = Files.walk(repository())) {
            // As scripts/check-native-property.sh: build output, test data and dot-directories are no modules.
            for (Path pom : poms.filter(p -> p.getFileName().toString().equals("pom.xml"))
                    .filter(p -> module(repository().relativize(p))).toList()) {
                String text = Files.readString(pom);
                boolean root = pom.getParent().equals(repository());
                long declared = Stream.of("<fpsot.native.since>", "<fpsot.native>").filter(text::contains).count();
                assertEquals(root ? 0 : 1, declared, "CAP-603 in " + repository().relativize(pom));
            }
        }
    }

    private static boolean module(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.startsWith(".") || name.equals("target") || name.equals("testdata")
                    || name.equals("node_modules")) {
                return false;
            }
        }
        return true;
    }

    @Then("it runs {string} natively for {string} and not for {string}")
    @Alors("il exécute {string} en natif pour {string} et pas pour {string}")
    public void nativeFor(String test, String yes, String no) {
        assertEquals("@QuarkusIntegrationTest", test);
        assertTrue(runtimeProperties.containsKey("fpsot.native.since"), yes);
        assertFalse(bomProperties.containsKey("fpsot.native.since"), no);
        assertEquals("jvm-only", bomProperties.get("fpsot.native"));
    }

    /** The count of the filings completed in a period, read from the chain of the registry through its API. */
    private static int expectedCount(Instant from, Instant to) {
        String base = Modes.remote() ? RegistryServer.url() : "";
        List<Map<String, Object>> chain = given().baseUri(base.isEmpty() ? "http://localhost" : base)
                .port(base.isEmpty() ? io.restassured.RestAssured.port : -1)
                .get("/registry/v1/registers/" + Registry.REGISTER + "/chain").then().statusCode(200).extract()
                .jsonPath().getList("$");
        int n = 0;
        for (Map<String, Object> entry : chain) {
            String completed = given().baseUri(base.isEmpty() ? "http://localhost" : base)
                    .port(base.isEmpty() ? io.restassured.RestAssured.port : -1)
                    .get("/registry/v1/filings/" + entry.get("filingId")).then().statusCode(200).extract()
                    .path("completedAt");
            Instant at = Instant.parse(completed);
            if (!at.isBefore(from) && at.isBefore(to)) {
                n++;
            }
        }
        return n;
    }

    private static Map<String, String> properties(String artifactId) throws IOException {
        String dir = artifactId.replace("fpsot-psc-registry-", "");
        String text = Files.readString(repository().resolve(dir).resolve("pom.xml"));
        Map<String, String> out = new java.util.HashMap<>();
        Matcher m = Pattern.compile("<(fpsot\\.native(?:\\.since)?)>([^<]+)</").matcher(text);
        while (m.find()) {
            out.put(m.group(1), m.group(2));
        }
        return out;
    }

    /** The root of the repository: the parent of the module of the assembly. */
    static Path repository() {
        return Path.of(System.getProperty("fpsot.app.basedir", ".")).toAbsolutePath().getParent();
    }
}
