// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;

import jakarta.persistence.PersistenceException;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.RegistryUnavailableException;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.junit.jupiter.api.Test;

/** A failure of the database while the register is locked is the same exception in both modes (CAP-501). */
class RegisterLockFailureTest {

    private final ServiceFixture fx = new ServiceFixture();

    @Test
    void aDatabaseFailureOnTheRegisterLockIsUnavailable() {
        LocalFilingService service = fx.service();
        Filing f = assertInstanceOf(SubmitResult.Accepted.class,
                service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-1"))).stored();
        PersistenceException lost = new PersistenceException("the connection was lost");
        fx.stores.lockFailure = lost;

        RegistryUnavailableException complete = assertThrows(RegistryUnavailableException.class,
                () -> service.complete(new FilingId(f.id()), new IdempotencyKey("c-1"),
                        new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null)));
        assertSame(lost, complete.getCause());
        assertThrows(RegistryUnavailableException.class, () -> service.withdraw(new FilingId(f.id()),
                new IdempotencyKey("w-1"), new Actor(f.actorId(), Set.of())));
    }
}
