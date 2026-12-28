// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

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

    static Response json(int status, byte[] body) {
        return Response.status(status).type(MediaType.APPLICATION_JSON_TYPE).entity(body).build();
    }

    static Response problem(int status, String type, String detail, String... errors) {
        StringBuilder b = new StringBuilder("{\"type\":\"https://fpsot.org/problems/").append(type)
                .append("\",\"title\":\"t\",\"status\":").append(status);
        if (detail != null) {
            b.append(",\"detail\":\"").append(detail).append('"');
        }
        if (errors.length > 0) {
            b.append(",\"errors\":[");
            for (int i = 0; i < errors.length; i++) {
                b.append(i == 0 ? "" : ",").append('"').append(errors[i]).append('"');
            }
            b.append(']');
        }
        b.append('}');
        return Response.status(status).type("application/problem+json")
                .entity(b.toString().getBytes(StandardCharsets.UTF_8)).build();
    }

    FakeFilingClient answer(Response response) {
        this.next = response;
        this.throwIt = false;
        return this;
    }

    /** Answers as the default exception mapper of the REST client does: it throws for a status of 400 or more. */
    FakeFilingClient answerByThrowing(Response response) {
        this.next = response;
        this.throwIt = true;
        return this;
    }

    private Response respond(String operation, List<String> values, String key, byte[] body) {
        calls.add(new Call(operation, values, key, body));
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
