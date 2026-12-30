// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** An in-process stand-in for the REST client: it answers every call with the next canned response. */
final class FakeFilingClient implements FilingClient {

    /** One recorded call: the operation, its path values, the idempotency key and the body. */
    record Call(String operation, List<String> values, String key, byte[] body) {
    }

    final List<Call> calls = new ArrayList<>();
    private Response next;
    private boolean throwIt;
    private RuntimeException failure;

    static Response json(int status, byte[] body) {
        return Response.status(status).type(MediaType.APPLICATION_JSON_TYPE).entity(body).build();
    }

    static Response problem(int status, String type, String detail, String... errors) {
        return problem(status, type, detail, Map.of(), errors);
    }

    static Response problem(int status, String type, String detail, Map<String, String> members, String... errors) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "https://fpsot.org/problems/" + type);
        body.put("title", "t");
        body.put("status", status);
        if (detail != null) {
            body.put("detail", detail);
        }
        if (errors.length > 0) {
            body.put("errors", List.of(errors));
        }
        body.putAll(members);
        return Response.status(status).type("application/problem+json").entity(ClientJson.write(body)).build();
    }

    FakeFilingClient answer(Response response) {
        this.next = response;
        this.throwIt = false;
        this.failure = null;
        return this;
    }

    /** Fails as the transport of the REST client does: a refused connection, a reset, a read timeout. */
    FakeFilingClient answerByThrowing(RuntimeException failure) {
        this.failure = failure;
        return this;
    }

    /** Answers as the default exception mapper of the REST client does: it throws for a status of 400 or more. */
    FakeFilingClient answerByThrowing(Response response) {
        this.next = response;
        this.throwIt = true;
        this.failure = null;
        return this;
    }

    private Response respond(String operation, List<String> values, String key, byte[] body) {
        calls.add(new Call(operation, values, key, body));
        if (failure != null) {
            throw failure;
        }
        if (throwIt) {
            throw new WebApplicationException(next);
        }
        return next;
    }

    Call last() {
        return calls.get(calls.size() - 1);
    }

    @Override
    public Response submit(String key, byte[] body) {
        return respond("submit", List.of(), key, body);
    }

    @Override
    public Response filing(String filingId) {
        return respond("filing", List.of(filingId), null, null);
    }

    @Override
    public Response complete(String filingId, String key, byte[] body) {
        return respond("complete", List.of(filingId), key, body);
    }

    @Override
    public Response withdraw(String filingId, String key, byte[] body) {
        return respond("withdraw", List.of(filingId), key, body);
    }

    @Override
    public Response snapshot(String registerCode, String validAt, String recordedAt) {
        List<String> values = new ArrayList<>();
        values.add(registerCode);
        values.add(validAt);
        values.add(recordedAt);
        return respond("snapshot", values, null, null);
    }

    @Override
    public Response chain(String registerCode) {
        return respond("chain", List.of(registerCode), null, null);
    }

    @Override
    public Response search(String registerCode, String key, byte[] body) {
        return respond("search", List.of(registerCode), key, body);
    }

    @Override
    public Response extract(String registerCode, String key, byte[] body) {
        return respond("extract", List.of(registerCode), key, body);
    }
}
