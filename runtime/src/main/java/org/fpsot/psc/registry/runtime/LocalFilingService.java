// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import jakarta.persistence.PersistenceException;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.AuthorizationEngine;
import org.fpsot.psc.registry.api.Clock;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.CurrentActor;
import org.fpsot.psc.registry.api.DecisionRequest;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.DecisionService;
import org.fpsot.psc.registry.api.EventPublisher;
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.FilingView;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.PartyDirectory;
import org.fpsot.psc.registry.api.ProblemMembers;
import org.fpsot.psc.registry.api.ProblemTypes;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.RegisterCode;
import org.fpsot.psc.registry.api.RegistryProblemException;
import org.fpsot.psc.registry.api.RegistryUnavailableException;
import org.fpsot.psc.registry.api.Resource;
import org.fpsot.psc.registry.api.Seal;
import org.fpsot.psc.registry.api.SealAndLog;
import org.fpsot.psc.registry.api.SearchRequest;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.api.WithdrawResult;
import org.fpsot.psc.registry.event.FilingRecordedEvent;
import org.fpsot.psc.registry.event.RegistryEvent;
import org.fpsot.psc.registry.event.RowChange;
import org.fpsot.psc.registry.event.StateChangedEvent;
import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.AssetIdentifier;
import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.DateInterval;
import org.fpsot.psc.registry.model.Deadline;
import org.fpsot.psc.registry.model.DeadlineStatus;
import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.Entitlement;
import org.fpsot.psc.registry.model.EntitlementTerm;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.ExtractField;
import org.fpsot.psc.registry.model.FieldPolicy;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.FilingChanges;
import org.fpsot.psc.registry.model.FilingParty;
import org.fpsot.psc.registry.model.FilingTypeDeclaration;
import org.fpsot.psc.registry.model.HistoryRow;
import org.fpsot.psc.registry.model.IdentifierScheme;
import org.fpsot.psc.registry.model.MatchingRule;
import org.fpsot.psc.registry.model.NormalizationStep;
import org.fpsot.psc.registry.model.Omission;
import org.fpsot.psc.registry.model.OwnerGroup;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.PublicityRegime;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.model.RowKind;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.RowSet;
import org.fpsot.psc.registry.model.SearchMode;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.Tombstone;
import org.fpsot.psc.registry.model.VisibilityClass;
import org.fpsot.psc.registry.rules.Canonical;
import org.fpsot.psc.registry.rules.Commitment;
import org.fpsot.psc.registry.rules.CorrectionCheck;
import org.fpsot.psc.registry.rules.DeadlineCalculator;
import org.fpsot.psc.registry.rules.FilingStatusMachine;
import org.fpsot.psc.registry.rules.Replay;
import org.fpsot.psc.registry.rules.RowVersion;
import org.fpsot.psc.registry.rules.RuleViolation;
import org.fpsot.psc.registry.rules.State;
import org.fpsot.psc.registry.rules.TermCalculator;
import org.fpsot.psc.registry.rules.Validity;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.arc.properties.IfBuildProperty;
import io.smallrye.common.annotation.Identifier;

/**
 * The in-process implementation of the filing service, present in embedded mode only (CAP-206, CAP-501).
 *
 * <p>
 * Each operation of this port runs in its own transaction (CAP-500); the provider types it calls join that
 * transaction (CAP-207). A completion checks the filing against the catalog and the profile, asks the decision
 * service, assigns the sequence, seals and logs the canonical bytes, writes the versions that the completion opens or
 * closes to the version tables (REG-043), and hands its events to the event publisher, whose default writes the outbox in the
 * same transaction
 * (CAP-410). Every final status, {@code completed}, {@code rejected} or {@code withdrawn}, takes the next sequence and
 * is sealed, chained, logged and recorded by a {@code filing.recorded} event (REG-030, REG-031, REG-102). A rejection
 * or a withdrawal opens no row and emits no {@code state.changed} (REG-026, REG-029). The events are also fired as CDI
 * events; an observer that needs the commit uses {@code @Observes(during = TransactionPhase.AFTER_SUCCESS)}.
 *
 * <p>
 * Idempotency (CAP-503): each write reserves its key in a short transaction of its own, which a concurrent request
 * with the same key sees as in flight. The key is marked done in the transaction of the write. A reservation that
 * stays undone for {@link #STALE_AFTER_SECONDS} seconds, after a crash, is taken over by the next request.
 */
@ApplicationScoped
@Typed(LocalFilingService.class)
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class LocalFilingService implements FilingService {

    /** The operation name of a submission, for its idempotency key. */
    static final String SUBMIT = "submit";

    private static final java.util.regex.Pattern FILING_ID = java.util.regex.Pattern
            .compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    /** The operation name of a completion. */
    static final String COMPLETE = "complete";
    /** The operation name of a withdrawal. */
    static final String WITHDRAW = "withdraw";
    /** The operation name of a search. */
    static final String SEARCH = "search";
    /** The operation name of an extract. */
    static final String EXTRACT = "extract";
    /** The action of reading a view above the public one (REG-012). */
    static final String VIEW = "view";
    /** The seconds after which an undone reservation is taken over. */
    static final long STALE_AFTER_SECONDS = 60;
    /** The outcome of a decision that lets a filing complete. */
    static final String GRANTED = "granted";

    private static final Logger LOG = Logger.getLogger(LocalFilingService.class);
    private static final HexFormat HEX = HexFormat.of();
    private static final List<NormalizationStep> DEFAULT_NORMALIZATION = List.of(NormalizationStep.UPPER_CASE,
            NormalizationStep.REMOVE_SPACES, NormalizationStep.REMOVE_HYPHENS);

    private final RegistryCatalog catalog;
    private final FilingStore filings;
    private final ChainStore chain;
    private final VersionStore versions;
    private final RecordStore records;
    private final PartyDirectory parties;
    private final DecisionService decisions;
    private final SealAndLog seals;
    private final AuthorizationEngine authorization;
    private final CurrentActor actors;
    private final EventPublisher publisher;
    private final Clock clock;
    private final RegistryEvents events;
    private final RegistryMetrics metrics;

    @Inject
    LocalFilingService(RegistryCatalog catalog, FilingStore filings, ChainStore chain, VersionStore versions,
            RecordStore records, @Identifier("registry") PartyDirectory parties,
            @Identifier("registry") DecisionService decisions, @Identifier("registry") SealAndLog seals,
            @Identifier("registry") AuthorizationEngine authorization, @Identifier("registry") CurrentActor actors,
            @Identifier("registry") EventPublisher publisher, @Identifier("registry") Clock clock,
            RegistryEvents events, RegistryMetrics metrics) {
        this.catalog = catalog;
        this.filings = filings;
        this.chain = chain;
        this.versions = versions;
        this.records = records;
        this.parties = parties;
        this.decisions = decisions;
        this.seals = seals;
        this.authorization = authorization;
        this.actors = actors;
        this.publisher = publisher;
        this.clock = clock;
        this.events = events;
        this.metrics = metrics;
    }

    // ---- Submission ---------------------------------------------------------------------------------------------

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public SubmitResult submit(FilingRequest request, IdempotencyKey key) {
        if (key == null) {
            return new SubmitResult.Invalid(List.of("the Idempotency-Key header is required (CAP-503)"));
        }
        if (request == null) {
            return new SubmitResult.Invalid(List.of("a filing request is required"));
        }
        Actor actor = actors.get().orElseThrow(LocalFilingService::noActor);
        Instant now = clock.now();
        String register = request.registerCode();
        String digest = digest(Canonical.bytes(Map.of("actor", actor.id(), "request", request)));
        Optional<FilingStore.KeyRecord> seen = live(filings.key(SUBMIT, register, key.value()), now);
        if (seen.isPresent()) {
            return replaySubmit(seen.get(), digest);
        }
        List<String> problems = validate(request);
        if (!problems.isEmpty()) {
            return new SubmitResult.Invalid(problems);
        }
        RegisterDeclaration reg = catalog.register(register).orElseThrow();
        String id = request.id() != null ? request.id() : UuidV7.of(now).toString();
        if (!filings.reserve(new FilingStore.KeyRecord(SUBMIT, register, key.value(), digest, id, false, now))) {
            return filings.key(SUBMIT, register, key.value()).map(r -> replaySubmit(r, digest)).orElseGet(
                    () -> new SubmitResult.Invalid(List.of("the idempotency key was released; send the request again")));
        }
        try {
            DomainPack pack = catalog.pack(reg);
            Filing filing = new Filing(id, now, now, request.extensions(), register, request.filingType(),
                    request.category(), null, null, now, request.effectiveAt(), null,
                    request.processingStatus() == null ? ProcessingStatus.RECEIVED : request.processingStatus(),
                    request.paymentStatus() == null ? firstOf(pack.paymentStatuses()) : request.paymentStatus(),
                    request.reviewStatus() == null ? firstOf(pack.reviewStatuses()) : request.reviewStatus(),
                    actor.id(), request.onBehalfOfPartyId(), request.authority(), request.parties(),
                    request.transferCause(), null, List.of(), request.evidence(), request.corrects(),
                    request.declaredFor(), request.destructionTargets(), request.retainedFilings(), request.destroys(),
                    request.legalBasis(), request.legalHoldCheckedAt(), request.exportsBeforeDestruction(),
                    request.migratedFrom(), request.changes());
            filings.insert(filing, key.value());
            filings.finish(SUBMIT, register, key.value(), id, now);
            metrics.submitted();
            return new SubmitResult.Accepted(filing);
        } catch (RuntimeException e) {
            filings.release(SUBMIT, register, key.value());
            throw e;
        }
    }

    private SubmitResult replaySubmit(FilingStore.KeyRecord seen, String digest) {
        if (!seen.done()) {
            return new SubmitResult.InFlight(seen.targetId());
        }
        if (!seen.digest().equals(digest)) {
            return new SubmitResult.Conflict(seen.targetId());
        }
        return filings.find(seen.targetId()).<SubmitResult> map(SubmitResult.Duplicate::new)
                .orElseGet(() -> new SubmitResult.Invalid(
                        List.of("the filing " + seen.targetId() + " of this key was destroyed")));
    }

    private List<String> validate(FilingRequest request) {
        List<String> problems = new ArrayList<>();
        Optional<RegisterDeclaration> reg = catalog.register(request.registerCode());
        if (reg.isEmpty()) {
            problems.add("register " + request.registerCode() + " is not kept by this application");
        } else {
            DomainPack pack = catalog.pack(reg.get());
            Optional<FilingTypeDeclaration> type = catalog.filingType(reg.get(), request.filingType());
            if (type.isEmpty()) {
                problems.add("filing type " + request.filingType() + " is not in the catalog of pack " + pack.code()
                        + " (REG-020)");
            } else if (type.get().category() != request.category()) {
                problems.add("filing type " + request.filingType() + " has the category "
                        + type.get().category().code() + ", not " + request.category().code());
            }
            if (request.processingStatus() != null && request.processingStatus() != ProcessingStatus.RECEIVED
                    && request.processingStatus() != ProcessingStatus.IN_PROGRESS) {
                problems.add("a new filing is received or in progress, not " + request.processingStatus().code());
            }
            if (request.paymentStatus() != null && !pack.paymentStatuses().contains(request.paymentStatus())) {
                problems.add("payment status " + request.paymentStatus() + " is not in pack " + pack.code());
            }
            if (request.reviewStatus() != null && !pack.reviewStatuses().contains(request.reviewStatus())) {
                problems.add("review status " + request.reviewStatus() + " is not in pack " + pack.code());
            }
        }
        Set<String> partyIds = new LinkedHashSet<>();
        partyIds.add(request.onBehalfOfPartyId());
        request.parties().stream().map(FilingParty::partyId).forEach(partyIds::add);
        for (String party : partyIds) {
            if (!parties.exists(party)) {
                problems.add("party " + party + " is unknown to the party directory (REG-061)");
            }
        }
        if (request.id() != null
                && (filings.find(request.id()).isPresent() || chain.tombstone(request.id()).isPresent())) {
            problems.add("filing id " + request.id() + " is already taken");
        }
        return problems;
    }

    // ---- Completion ---------------------------------------------------------------------------------------------

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public CompletionResult complete(FilingId filingId, IdempotencyKey key, CompletionRequest request) {
        Objects.requireNonNull(filingId, "filingId");
        Objects.requireNonNull(key, "the Idempotency-Key header is required (CAP-503)");
        Objects.requireNonNull(request, "request");
        String id = filingId.value();
        Optional<Actor> actor = actors.get();
        if (actor.isEmpty()) {
            return new CompletionResult.Refused(RefusalReason.FORBIDDEN, "no authenticated actor may complete filing "
                    + id);
        }
        // The key checks read the clock for stale reservations only; the completion reads it again under the lock.
        Instant seenAt = clock.now();
        String digest = digest(completionForm(actor.get(), request));
        Optional<FilingStore.KeyRecord> seen = live(filings.key(COMPLETE, id, key.value()), seenAt);
        if (seen.isPresent()) {
            checkReplay(seen.get(), digest);
            return currentCompletion(id);
        }
        Optional<Filing> found = filings.findForUpdate(id);
        // A request with the same key may have held the row until now: replay its answer.
        Optional<FilingStore.KeyRecord> meanwhile = live(filings.key(COMPLETE, id, key.value()), seenAt);
        if (meanwhile.isPresent()) {
            checkReplay(meanwhile.get(), digest);
            return currentCompletion(id);
        }
        if (found.isEmpty()) {
            return chain.tombstone(id).isPresent()
                    ? new CompletionResult.Refused(RefusalReason.FINAL_STATUS, "filing " + id + " was destroyed")
                    : new CompletionResult.Refused(RefusalReason.NOT_FOUND, "no filing " + id);
        }
        Filing filing = found.get();
        // REG-030: one filing of a register at a time; the lock order is filing row, then register.
        lockRegister(filing.registerCode());
        if (FilingStatusMachine.isFinal(filing.processingStatus())) {
            return new CompletionResult.Refused(RefusalReason.FINAL_STATUS,
                    "filing " + id + " is already " + filing.processingStatus().code());
        }
        if (!authorization.allow(actor.get(), COMPLETE, new Resource("filing", id, filing.registerCode()))) {
            return new CompletionResult.Refused(RefusalReason.FORBIDDEN,
                    "actor " + actor.get().id() + " may not complete filing " + id);
        }
        if (!FilingStatusMachine.canTransition(filing.processingStatus(), request.target())) {
            return new CompletionResult.Refused(RefusalReason.INVALID_TRANSITION, "filing " + id + " cannot go from "
                    + filing.processingStatus().code() + " to " + request.target().code());
        }
        RegisterDeclaration reg = catalog.register(filing.registerCode()).orElseThrow(
                () -> new IllegalStateException("register " + filing.registerCode() + " is no longer kept"));
        // REG-030, REG-042: the instant of the final status is read once, under the lock of the register, so the
        // completion instants follow the sequence. The seal, the log shard and the events take this instant.
        Instant now = clock.now();
        if (!filings.reserve(new FilingStore.KeyRecord(COMPLETE, id, key.value(), digest, id, false, now))) {
            throw inFlight(id);
        }
        try {
            CompletionResult result = request.target() == ProcessingStatus.REJECTED
                    ? reject(filing, now, request.reason(), List.of())
                    : completeFiling(filing, reg, now);
            if (result instanceof CompletionResult.Refused) {
                // A referred decision leaves the filing open: the same key may complete it later.
                filings.release(COMPLETE, id, key.value());
            } else {
                filings.finish(COMPLETE, id, key.value(), id, now);
            }
            return result;
        } catch (RuntimeException e) {
            filings.release(COMPLETE, id, key.value());
            throw e;
        }
    }

    private CompletionResult currentCompletion(String id) {
        Optional<Filing> f = filings.find(id);
        if (f.isEmpty()) {
            return new CompletionResult.Refused(RefusalReason.FINAL_STATUS, "filing " + id + " was destroyed");
        }
        return switch (f.get().processingStatus()) {
            case COMPLETED -> new CompletionResult.Completed(f.get());
            case REJECTED -> new CompletionResult.Rejected(f.get(), filings.rejectionReason(id).orElse("rejected"));
            default -> new CompletionResult.Refused(RefusalReason.INVALID_TRANSITION,
                    "filing " + id + " is " + f.get().processingStatus().code());
        };
    }

    /**
     * Locks a register for the rest of the transaction (REG-030). A failure of the database here, such as a lost
     * connection or a lock timeout, is a fault of the infrastructure: the caller sees the exception of the port that
     * the remote mode throws too (CAP-501).
     */
    private void lockRegister(String registerCode) {
        try {
            filings.lockRegister(registerCode);
        } catch (PersistenceException e) {
            throw new RegistryUnavailableException(0, "the register " + registerCode + " cannot be locked", e);
        }
    }

    private CompletionResult reject(Filing filing, Instant now, String reason, List<String> decisionIds) {
        List<String> ids = new ArrayList<>(filing.decisionIds());
        ids.addAll(decisionIds);
        Filing rejected = sealAndStore(sequenced(filing, ProcessingStatus.REJECTED, now, filing.deadlineStatus(), ids,
                filing.changes()), reason);
        emit(List.of(FilingRecordedEvent.from(rejected)));
        metrics.rejected();
        LOG.debugf("filing %s rejected: %s", filing.id(), reason);
        return new CompletionResult.Rejected(rejected, reason);
    }

    private CompletionResult completeFiling(Filing filing, RegisterDeclaration reg, Instant now) {
        String register = filing.registerCode();
        DomainPack pack = catalog.pack(reg);
        ZoneId zone = catalog.zone(reg);
        LocalDate effective = LocalDate.ofInstant(filing.effectiveAt(), zone);
        Map<String, Tombstone> tombstones = new LinkedHashMap<>();
        chain.tombstones(register).forEach(t -> tombstones.put(t.filingId(), t));

        // The catalog entry that governs the changes: the corrected filing's for a correction.
        String governing = filing.filingType();
        if (filing.category() == FilingCategory.CORRECTION) {
            Optional<Filing> target = filing.corrects() == null ? Optional.empty() : filings.find(filing.corrects());
            if (CorrectionCheck.check(filing, target, tombstones) instanceof CorrectionCheck.Rejected r) {
                return reject(filing, now, r.reason(), List.of());
            }
            governing = target.map(Filing::filingType)
                    .orElseGet(() -> tombstones.get(filing.corrects()).filingType());
        }
        Optional<FilingTypeDeclaration> type = catalog.filingType(reg, governing);
        if (type.isEmpty()) {
            return reject(filing, now, "filing type " + governing + " is not in the catalog (REG-020)", List.of());
        }
        String problem = checkChanges(filing.changes(), type.get());
        if (problem != null) {
            return reject(filing, now, problem, List.of());
        }
        List<Filing> held = new ArrayList<>(filings.completed(register));
        List<Filing> heldBefore = List.copyOf(held);
        List<Tombstone> newTombstones = new ArrayList<>();
        if (filing.category() == FilingCategory.DESTRUCTION) {
            for (String destroyed : filing.destroys()) {
                Optional<Filing> h = held.stream().filter(f -> f.id().equals(destroyed)).findFirst();
                if (h.isPresent()) {
                    ChainEntry entry = chain.entry(destroyed).orElseThrow(() -> new IllegalStateException(
                            "completed filing " + destroyed + " has no chain entry"));
                    newTombstones.add(Replay.tombstone(h.get(), filing.id(), entry.commitment()));
                    held.remove(h.get());
                } else if (!tombstones.containsKey(destroyed)) {
                    return reject(filing, now, "destruction names filing " + destroyed
                            + ", which the register does not hold", List.of());
                }
            }
        }

        // Deadline (REG-024) and term (REG-073) of the profile.
        DeadlineStatus deadlineStatus = null;
        Optional<Deadline> deadline = reg.deadlines().stream()
                .filter(d -> d.filingType().equals(filing.filingType())
                        && TermCalculator.inForce(d.validity(), effective))
                .findFirst();
        if (deadline.isPresent()) {
            if (DeadlineCalculator.mayReject(filing.submittedAt(), filing.effectiveAt(), deadline.get(), zone)) {
                return reject(filing, now, "the filing came after its deadline, which bars it (REG-024)", List.of());
            }
            deadlineStatus = DeadlineCalculator.status(filing.submittedAt(), filing.effectiveAt(), deadline.get(),
                    zone);
        }
        FilingChanges changes = withTerms(filing, reg, zone, effective);

        // Eligibility (REG-026): a refusal rejects the filing before any row, chain entry or event.
        DecisionResult decision = decisions.decide(new DecisionRequest(StubDecisionService.ELIGIBILITY, register,
                filing.id(), Map.of(StubDecisionService.FILING_TYPE, filing.filingType(), "category",
                        filing.category().code(), "effectiveAt", filing.effectiveAt().toString())));
        List<String> decisionIds = new ArrayList<>(filing.decisionIds());
        decisionIds.add(decision.recordId());
        switch (decision) {
            case DecisionResult.Decided d when !GRANTED.equals(d.outcome()) -> {
                return reject(filing, now, "the eligibility decision " + d.recordId() + " is " + d.outcome()
                        + " (REG-026)", List.of(d.recordId()));
            }
            case DecisionResult.Referred r -> {
                return new CompletionResult.Refused(RefusalReason.INVALID_TRANSITION,
                        "the eligibility decision " + r.recordId() + " was referred; the filing waits");
            }
            case DecisionResult.InsufficientInformation i -> {
                return new CompletionResult.Refused(RefusalReason.INVALID_TRANSITION, "the eligibility decision "
                        + i.recordId() + " lacks the facts " + i.missingFacts());
            }
            default -> {
                // Granted or not applicable: the filing completes.
            }
        }

        Filing done = sequenced(filing, ProcessingStatus.COMPLETED, now, deadlineStatus, decisionIds, changes);
        long sequence = done.sequence();
        held.add(done);
        List<Tombstone> allTombstones = new ArrayList<>(tombstones.values());
        allTombstones.addAll(newTombstones);
        List<RowVersion> rows;
        List<RowVersion> previous;
        try {
            rows = replay(pack, zone, held, allTombstones).versions(now);
            previous = heldBefore.isEmpty() && tombstones.isEmpty() ? List.of()
                    : replay(pack, zone, heldBefore, List.copyOf(tombstones.values())).versions(now);
        } catch (RuleViolation e) {
            // A rule of the replay refuses the filing: a rejection, sealed like any other (REG-030).
            return reject(filing, now, e.reason(), List.of());
        } catch (RuntimeException e) {
            // Anything else is a fault: the request fails, the transaction rolls back and the filing stays open.
            LOG.errorf(e, "the replay of register %s failed on filing %s", register, filing.id());
            throw new IllegalStateException("the replay of register " + register + " failed on filing " + filing.id(),
                    e);
        }

        // Seal, chain and log, then the tombstones, the versions and the events, all in this transaction.
        sealAndStore(done, null);
        for (Tombstone t : newTombstones) {
            filings.delete(t.filingId());
            chain.addTombstone(t);
        }
        // REG-043: only the versions that this completion opens or closes change, at its completion instant.
        Set<RowVersion> before = new LinkedHashSet<>(previous);
        Set<RowVersion> after = new LinkedHashSet<>(rows);
        List<RowVersion> opened = rows.stream().filter(v -> !before.contains(v)).toList();
        List<RowVersion> closed = previous.stream().filter(v -> !after.contains(v)).toList();
        Set<String> destroyed = new LinkedHashSet<>();
        newTombstones.forEach(t -> destroyed.add(t.filingId()));
        versions.apply(register, opened, closed, destroyed, now);
        List<RegistryEvent> out = new ArrayList<>();
        out.add(FilingRecordedEvent.from(done));
        List<RowChange> changed = rowChanges(done, newTombstones);
        if (!changed.isEmpty()) {
            out.add(new StateChangedEvent(done.id(), register, sequence, done.effectiveAt(), changed));
        }
        emit(out);
        metrics.completed();
        LOG.debugf("filing %s completed as sequence %d of %s", done.id(), sequence, register);
        return new CompletionResult.Completed(done);
    }

    /**
     * Replays the filings and tombstones of a register. A rule refusal is a {@link RuleViolation}; any other exception
     * is a fault.
     */
    State replay(DomainPack pack, ZoneId zone, List<Filing> held, List<Tombstone> tombstones) {
        return new Replay(pack, zone).replay(held, tombstones);
    }

    private static String checkChanges(FilingChanges changes, FilingTypeDeclaration type) {
        if (changes == null) {
            return null;
        }
        Set<RowKind> opened = new TreeSet<>();
        RowSet opens = changes.opens();
        if (opens != null) {
            if (!opens.assets().isEmpty()) {
                opened.add(RowKind.ASSET);
            }
            if (!opens.ownerGroups().isEmpty()) {
                opened.add(RowKind.OWNER_GROUP);
            }
            if (!opens.entitlements().isEmpty()) {
                opened.add(RowKind.ENTITLEMENT);
            }
            if (!opens.encumbrances().isEmpty()) {
                opened.add(RowKind.ENCUMBRANCE);
            }
        }
        for (RowKind k : opened) {
            if (!type.mayOpen().contains(k)) {
                return "filing type " + type.code() + " may not open " + k.code() + " rows (REG-021)";
            }
        }
        for (RowReference ref : changes.ends()) {
            if (!type.mayEnd().contains(ref.kind())) {
                return "filing type " + type.code() + " may not end " + ref.kind().code() + " rows (REG-021)";
            }
        }
        return null;
    }

    private FilingChanges withTerms(Filing filing, RegisterDeclaration reg, ZoneId zone, LocalDate effective) {
        FilingChanges c = filing.changes();
        if (c == null || c.opens() == null || c.opens().entitlements().isEmpty()) {
            return c;
        }
        List<Entitlement> entitlements = new ArrayList<>();
        for (Entitlement e : c.opens().entitlements()) {
            Optional<EntitlementTerm> term = reg.terms().stream()
                    .filter(t -> t.entitlementClass().equals(e.entitlementClass())
                            && t.startsWith().contains(filing.filingType())
                            && TermCalculator.inForce(t.validity(), effective))
                    .findFirst();
            if (term.isPresent()) {
                Validity v = TermCalculator.validity(filing.effectiveAt(), term.get(), zone);
                entitlements.add(new Entitlement(e.id(), e.createdAt(), e.updatedAt(), e.extensions(),
                        e.createdByFiling(), e.endedByFiling(), e.validFrom(), e.validTo(), e.entitlementClass(),
                        e.number(), new DateInterval(v.from(), v.to()), e.lifecycleState(), e.state(), e.parties(),
                        e.assetIds(), e.conditions()));
            } else {
                entitlements.add(e);
            }
        }
        RowSet o = c.opens();
        return new FilingChanges(new RowSet(o.assets(), o.ownerGroups(), entitlements, o.encumbrances()), c.ends(),
                c.restates());
    }

    /**
     * Gives a filing its final status, the next sequence of its register and the commitment before it (REG-030).
     *
     * <p>
     * The caller holds the lock of the register (REG-030); taking it again here is harmless, as the lock is
     * reentrant, and keeps every final status behind it.
     */
    private Filing sequenced(Filing filing, ProcessingStatus status, Instant now, DeadlineStatus deadlineStatus,
            List<String> decisionIds, FilingChanges changes) {
        lockRegister(filing.registerCode());
        Optional<ChainEntry> last = chain.last(filing.registerCode());
        long sequence = last.map(e -> e.sequence() + 1).orElse(1L);
        String previous = last.map(ChainEntry::commitment).orElse(null);
        return copy(filing, status, sequence, previous, now, now, deadlineStatus, decisionIds, changes);
    }

    /** Seals and logs a filing in its final status, appends its chain entry and keeps its salt (REG-031, REG-032). */
    private Filing sealAndStore(Filing done, String rejectionReason) {
        byte[] sealed = Canonical.bytes(done);
        Seal seal = seals.seal(done.id(), sealed);
        chain.append(new ChainEntry(done.registerCode(), done.sequence(), done.id(), seal.commitment()));
        chain.saveSalt(done.id(), seal.salt());
        filings.update(done, rejectionReason, sealed);
        return done;
    }

    /** Publishes events in this transaction, then fires them in process. */
    private void emit(List<RegistryEvent> out) {
        out.forEach(publisher::publish);
        out.forEach(events::fire);
    }

    private static List<RowChange> rowChanges(Filing done, List<Tombstone> destroyed) {
        List<RowChange> out = new ArrayList<>();
        FilingChanges c = done.changes();
        if (c != null) {
            if (c.opens() != null) {
                c.opens().assets().forEach(r -> out.add(new RowChange(RowKind.ASSET, r.id(), RowChange.Change.OPENED)));
                c.opens().ownerGroups().forEach(
                        r -> out.add(new RowChange(RowKind.OWNER_GROUP, r.id(), RowChange.Change.OPENED)));
                c.opens().entitlements().forEach(
                        r -> out.add(new RowChange(RowKind.ENTITLEMENT, r.id(), RowChange.Change.OPENED)));
                c.opens().encumbrances().forEach(
                        r -> out.add(new RowChange(RowKind.ENCUMBRANCE, r.id(), RowChange.Change.OPENED)));
            }
            c.ends().forEach(r -> out.add(new RowChange(r.kind(), r.entityId(), RowChange.Change.ENDED)));
        }
        // Two destroyed filings may have opened the same row, such as an issue and its correction: one row each.
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        for (Tombstone t : destroyed) {
            t.opened().stream().filter(r -> seen.add(r.kind().code() + "/" + r.entityId()))
                    .forEach(r -> out.add(new RowChange(r.kind(), r.entityId(), RowChange.Change.DESTROYED)));
        }
        return out;
    }

    // ---- Withdrawal ---------------------------------------------------------------------------------------------

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public WithdrawResult withdraw(FilingId filingId, IdempotencyKey key) {
        Objects.requireNonNull(filingId, "filingId");
        Objects.requireNonNull(key, "the Idempotency-Key header is required (CAP-503)");
        String id = filingId.value();
        Optional<Actor> current = actors.get();
        if (current.isEmpty()) {
            return new WithdrawResult.Refused(RefusalReason.FORBIDDEN, "no authenticated actor may withdraw filing "
                    + id);
        }
        Actor actor = current.get();
        Instant seenAt = clock.now();
        String digest = digest(actorForm(actor));
        Optional<FilingStore.KeyRecord> seen = live(filings.key(WITHDRAW, id, key.value()), seenAt);
        if (seen.isPresent()) {
            checkReplay(seen.get(), digest);
            return currentWithdrawal(id);
        }
        Optional<Filing> found = filings.findForUpdate(id);
        Optional<FilingStore.KeyRecord> meanwhile = live(filings.key(WITHDRAW, id, key.value()), seenAt);
        if (meanwhile.isPresent()) {
            checkReplay(meanwhile.get(), digest);
            return currentWithdrawal(id);
        }
        if (found.isEmpty()) {
            return new WithdrawResult.Refused(
                    chain.tombstone(id).isPresent() ? RefusalReason.FINAL_STATUS : RefusalReason.NOT_FOUND,
                    "no filing " + id + " to withdraw");
        }
        Filing filing = found.get();
        lockRegister(filing.registerCode());
        if (FilingStatusMachine.isFinal(filing.processingStatus())) {
            return new WithdrawResult.Refused(RefusalReason.FINAL_STATUS,
                    "filing " + id + " is already " + filing.processingStatus().code());
        }
        if (!actor.id().equals(filing.actorId())
                && !authorization.allow(actor, WITHDRAW, new Resource("filing", id, filing.registerCode()))) {
            return new WithdrawResult.Refused(RefusalReason.FORBIDDEN,
                    "actor " + actor.id() + " may not withdraw filing " + id);
        }
        if (!FilingStatusMachine.canTransition(filing.processingStatus(), ProcessingStatus.WITHDRAWN)) {
            return new WithdrawResult.Refused(RefusalReason.INVALID_TRANSITION,
                    "filing " + id + " cannot be withdrawn from " + filing.processingStatus().code());
        }
        // As for a completion: the instant of the final status is read under the lock of the register.
        Instant now = clock.now();
        if (!filings.reserve(new FilingStore.KeyRecord(WITHDRAW, id, key.value(), digest, id, false, now))) {
            throw inFlight(id);
        }
        try {
            Filing withdrawn = sealAndStore(sequenced(filing, ProcessingStatus.WITHDRAWN, now,
                    filing.deadlineStatus(), filing.decisionIds(), filing.changes()), null);
            emit(List.of(FilingRecordedEvent.from(withdrawn)));
            filings.finish(WITHDRAW, id, key.value(), id, now);
            return new WithdrawResult.Withdrawn(withdrawn);
        } catch (RuntimeException e) {
            filings.release(WITHDRAW, id, key.value());
            throw e;
        }
    }

    private WithdrawResult currentWithdrawal(String id) {
        return filings.find(id).filter(f -> f.processingStatus() == ProcessingStatus.WITHDRAWN)
                .<WithdrawResult> map(WithdrawResult.Withdrawn::new)
                .orElseGet(() -> new WithdrawResult.Refused(RefusalReason.INVALID_TRANSITION,
                        "filing " + id + " is not withdrawn"));
    }

    // ---- Reads --------------------------------------------------------------------------------------------------

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public Optional<FilingView> filing(FilingId filingId) {
        String id = Objects.requireNonNull(filingId, "filingId").value();
        Optional<Filing> f = filings.find(id);
        if (f.isPresent()) {
            return Optional.of(new FilingView.Present(f.get()));
        }
        return chain.tombstone(id).map(FilingView.Destroyed::new);
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public StateSnapshot snapshot(RegisterCode registerCode, Instant validAt, Instant recordedAt) {
        RegisterDeclaration reg = known(registerCode.value());
        Instant now = clock.now();
        return state(reg).snapshot(validAt == null ? now : validAt, recordedAt == null ? now : recordedAt);
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public List<ChainEntry> chain(RegisterCode registerCode) {
        return chain.chain(known(registerCode.value()).code());
    }

    private RegisterDeclaration known(String code) {
        return catalog.register(code)
                .orElseThrow(() -> new RegistryProblemException(404, ProblemTypes.NOT_FOUND,
                        "register " + code + " is not kept here", List.of()));
    }

    private State state(RegisterDeclaration reg) {
        Replay replay = new Replay(catalog.pack(reg), catalog.zone(reg));
        List<Filing> held = filings.completed(reg.code());
        List<Tombstone> tombstones = chain.tombstones(reg.code());
        return held.isEmpty() && tombstones.isEmpty() ? replay.empty(reg.code()) : replay.replay(held, tombstones);
    }

    // ---- Search and extract -------------------------------------------------------------------------------------

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public SearchRecord search(SearchRequest request, IdempotencyKey key) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(key, "the Idempotency-Key header is required (CAP-503)");
        Instant now = clock.now();
        String digest = digest(Canonical.bytes(request));
        Optional<FilingStore.KeyRecord> seen = live(filings.key(SEARCH, request.registerCode(), key.value()), now);
        if (seen.isPresent()) {
            checkReplay(seen.get(), digest);
            return records.search(seen.get().targetId()).orElseThrow();
        }
        RegisterDeclaration reg = known(request.registerCode());
        SearchMode mode = reg.searchModes().stream().filter(m -> m.code().equals(request.mode())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "search mode " + request.mode() + " is not declared for register " + reg.code()));
        if (mode.matching() == MatchingRule.SIMILAR) {
            throw new IllegalArgumentException("the similar matching of mode " + mode.code() + " is not supported");
        }
        List<AssetIdentifier> keys = new ArrayList<>();
        for (String scheme : mode.keys()) {
            String value = request.keys().get(scheme);
            if (value == null) {
                throw new IllegalArgumentException("search mode " + mode.code() + " needs the key " + scheme);
            }
            keys.add(new AssetIdentifier(scheme, value, normalize(catalog.pack(reg), scheme, value)));
        }
        StateSnapshot snapshot = state(reg).snapshot(request.validAt() == null ? now : request.validAt(), now);
        Set<String> found = new TreeSet<>();
        for (Asset a : snapshot.assets()) {
            if (matches(keys, a.identifiers(), mode.matching())) {
                found.add(a.id());
            }
        }
        for (Entitlement e : snapshot.entitlements()) {
            if (matches(keys, List.of(e.number()), mode.matching())) {
                found.add(e.id());
            }
        }
        String id = UuidV7.of(now).toString();
        if (!filings.reserve(new FilingStore.KeyRecord(SEARCH, reg.code(), key.value(), digest, id, false, now))) {
            throw inFlight(reg.code());
        }
        try {
            SearchRecord record = new SearchRecord(id, now, now, null, reg.code(), mode.code(), keys, now,
                    snapshot.lastFilingSequence(), List.copyOf(found), false, null);
            records.saveSearch(record);
            filings.finish(SEARCH, reg.code(), key.value(), id, now);
            return record;
        } catch (RuntimeException e) {
            filings.release(SEARCH, reg.code(), key.value());
            throw e;
        }
    }

    private static boolean matches(List<AssetIdentifier> keys, List<AssetIdentifier> identifiers,
            MatchingRule matching) {
        for (AssetIdentifier k : keys) {
            boolean hit = identifiers.stream().anyMatch(i -> i.scheme().equals(k.scheme())
                    && (matching == MatchingRule.EXACT ? i.value().equals(k.value())
                            : i.searchKey().equals(k.searchKey())));
            if (!hit) {
                return false;
            }
        }
        return true;
    }

    private static String normalize(DomainPack pack, String scheme, String value) {
        List<NormalizationStep> steps = pack.identifierSchemes().stream().filter(s -> s.code().equals(scheme))
                .map(IdentifierScheme::normalization).findFirst().orElse(DEFAULT_NORMALIZATION);
        String out = value;
        for (NormalizationStep step : steps) {
            out = switch (step) {
                case UPPER_CASE -> out.toUpperCase(java.util.Locale.ROOT);
                case REMOVE_SPACES -> out.replace(" ", "");
                case REMOVE_HYPHENS -> out.replace("-", "");
            };
        }
        return out;
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public Extract extract(ExtractRequest request, IdempotencyKey key) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(key, "the Idempotency-Key header is required (CAP-503)");
        RegisterDeclaration reg = known(request.registerCode());
        checkView(reg, request.view());
        Instant now = clock.now();
        String digest = digest(Canonical.bytes(request));
        Optional<FilingStore.KeyRecord> seen = live(filings.key(EXTRACT, request.registerCode(), key.value()), now);
        if (seen.isPresent()) {
            checkReplay(seen.get(), digest);
            return records.extract(seen.get().targetId()).orElseThrow();
        }
        Instant validAt = request.validAt() == null ? now : request.validAt();
        Instant recordedAt = request.recordedAt() == null ? now : request.recordedAt();
        StateSnapshot snapshot = state(reg).snapshot(validAt, recordedAt);
        // The public view of a closed register neither confirms nor denies a record (REG-012): no subject, no field
        // and no last filing, only the omitted fields. Any other extract states its subjects (REG-084).
        boolean silent = request.view() == VisibilityClass.PUBLIC && reg.publicityRegime() == PublicityRegime.CLOSED;
        if (request.subjects().isEmpty() && !silent) {
            throw new IllegalArgumentException("the extract must state its subjects");
        }
        List<RowReference> subjects = silent ? List.of() : request.subjects();
        Map<String, HistoryRow> rows = rowsOf(snapshot, subjects);
        Map<String, FieldPolicy> policies = new LinkedHashMap<>();
        catalog.pack(reg).fieldDefaults().forEach(p -> policies.put(p.path(), p));
        reg.fieldPolicies().forEach(p -> policies.put(p.path(), p));
        List<ExtractField> fields = new ArrayList<>();
        Map<String, Omission> omissions = new LinkedHashMap<>();
        for (FieldPolicy p : policies.values()) {
            int dot = p.path().indexOf('.');
            if (dot < 0) {
                continue;
            }
            String kind = p.path().substring(0, dot);
            List<HistoryRow> of = rows.values().stream().filter(r -> r.getClass().getSimpleName().equals(kind))
                    .toList();
            if (p.visibility().ordinal() > request.view().ordinal() && (silent || !of.isEmpty())) {
                omissions.putIfAbsent(p.path(), new Omission(p.path(), p.omissionReason()));
                continue;
            }
            if (of.isEmpty() || p.visibility().ordinal() > request.view().ordinal()) {
                continue;
            }
            for (HistoryRow r : of) {
                for (Object value : values(r, p.path().substring(dot + 1))) {
                    fields.add(new ExtractField(p.path(), ((org.fpsot.psc.registry.model.Entity) r).id(), value));
                }
            }
        }
        long lastSequence = snapshot.lastFilingSequence();
        String lastFilingId = silent ? null
                : chain.chain(reg.code()).stream().filter(e -> e.sequence() == lastSequence)
                        .map(ChainEntry::filingId).findFirst().orElse(null);
        String id = UuidV7.of(now).toString();
        if (!filings.reserve(new FilingStore.KeyRecord(EXTRACT, reg.code(), key.value(), digest, id, false, now))) {
            throw inFlight(reg.code());
        }
        try {
            Extract extract = new Extract(id, now, now, null, reg.code(), request.extractType(), subjects,
                    request.view(), request.accessPolicy(), validAt, recordedAt, lastSequence, lastFilingId, fields,
                    List.copyOf(omissions.values()), now);
            byte[] salt = new byte[Seal.MIN_SALT_LENGTH];
            SecureRandoms.RANDOM.nextBytes(salt);
            records.saveExtract(extract, salt, Commitment.of(salt, Canonical.bytes(extract)).hex());
            filings.finish(EXTRACT, reg.code(), key.value(), id, now);
            return extract;
        } catch (RuntimeException e) {
            filings.release(EXTRACT, reg.code(), key.value());
            throw e;
        }
    }

    /**
     * Honors a view above the public one only when the authorization engine allows it to the actor (REG-012). The
     * public view needs no actor.
     */
    private void checkView(RegisterDeclaration reg, VisibilityClass view) {
        if (view == null || view == VisibilityClass.PUBLIC) {
            return;
        }
        Optional<Actor> actor = actors.get();
        if (actor.isEmpty() || !authorization.allow(actor.get(), VIEW, new Resource(VIEW, view.code(), reg.code()))) {
            throw new RegistryProblemException(403, ProblemTypes.FORBIDDEN,
                    "the actor may not read the view " + view.code() + " of register " + reg.code(), List.of(),
                    Map.of(ProblemMembers.REASON, RefusalReason.FORBIDDEN.code()));
        }
    }

    /** No actor: the request has no authenticated identity, which the routes of the API never let through. */
    private static RegistryProblemException noActor() {
        return new RegistryProblemException(403, ProblemTypes.FORBIDDEN,
                "no authenticated actor: the registry takes the actor from the security identity of the request",
                List.of(), Map.of(ProblemMembers.REASON, RefusalReason.FORBIDDEN.code()));
    }

    /** The rows of the subjects, with the assets of an entitlement and the owner groups of an asset. */
    private static Map<String, HistoryRow> rowsOf(StateSnapshot s, List<RowReference> subjects) {
        Map<String, HistoryRow> out = new LinkedHashMap<>();
        for (RowReference ref : subjects) {
            switch (ref.kind()) {
                case ENTITLEMENT -> s.entitlements().stream().filter(e -> e.id().equals(ref.entityId()))
                        .forEach(e -> {
                            out.put(e.id(), e);
                            e.assetIds().forEach(a -> addAsset(s, a, out));
                        });
                case ASSET -> addAsset(s, ref.entityId(), out);
                case OWNER_GROUP -> s.ownerGroups().stream().filter(g -> g.id().equals(ref.entityId()))
                        .forEach(g -> out.put(g.id(), g));
                case ENCUMBRANCE -> s.encumbrances().stream().filter(c -> c.id().equals(ref.entityId()))
                        .forEach(c -> out.put(c.id(), c));
            }
        }
        return out;
    }

    private static void addAsset(StateSnapshot s, String assetId, Map<String, HistoryRow> out) {
        s.assets().stream().filter(a -> a.id().equals(assetId)).forEach(a -> out.put(a.id(), a));
        for (OwnerGroup g : s.ownerGroups()) {
            if (g.assetId().equals(assetId)) {
                out.put(g.id(), g);
            }
        }
    }

    private static List<Object> values(Object row, String path) {
        try {
            List<JsonNode> nodes = List.of(Canonical.reader().readTree(Canonical.bytes(row)));
            for (String segment : path.split("\\.")) {
                List<JsonNode> next = new ArrayList<>();
                for (JsonNode n : nodes) {
                    JsonNode child = n.get(segment);
                    if (child == null || child.isNull()) {
                        continue;
                    }
                    if (child.isArray()) {
                        child.forEach(next::add);
                    } else {
                        next.add(child);
                    }
                }
                nodes = next;
            }
            List<Object> out = new ArrayList<>();
            for (JsonNode n : nodes) {
                out.add(Canonical.reader().treeToValue(n, Object.class));
            }
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---- Idempotency helpers ------------------------------------------------------------------------------------

    /** Drops a reservation that stayed undone past its time, so that the next request takes it over. */
    private Optional<FilingStore.KeyRecord> live(Optional<FilingStore.KeyRecord> record, Instant now) {
        if (record.isPresent() && !record.get().done()
                && record.get().reservedAt().plusSeconds(STALE_AFTER_SECONDS).isBefore(now)) {
            FilingStore.KeyRecord r = record.get();
            filings.release(r.operation(), r.scope(), r.key());
            return Optional.empty();
        }
        return record;
    }

    /** A request with the same key still runs: 409, as the remote mode answers (CAP-501, CAP-503). */
    static RegistryProblemException inFlight(String firstId) {
        return new RegistryProblemException(409, ProblemTypes.IDEMPOTENCY_KEY_IN_USE,
                "a request with the same idempotency key is in flight, for " + firstId, List.of(), firstFiling(firstId));
    }

    /** The key was used with another request: 422, as the remote mode answers (CAP-501, CAP-503). */
    static RegistryProblemException reused(String firstId) {
        return new RegistryProblemException(422, ProblemTypes.IDEMPOTENCY_KEY_REUSED,
                "the idempotency key was already used with another request, for " + firstId, List.of(),
                firstFiling(firstId));
    }

    /** Names the first filing of a key; a search or an extract keys on its register, which is no filing. */
    private static Map<String, String> firstFiling(String id) {
        return FILING_ID.matcher(id).matches() ? Map.of(ProblemMembers.FIRST_FILING_ID, id) : Map.of();
    }

    private static void checkReplay(FilingStore.KeyRecord seen, String digest) {
        if (!seen.done()) {
            throw inFlight(seen.targetId());
        }
        if (!seen.digest().equals(digest)) {
            throw reused(seen.targetId());
        }
    }

    private static Map<String, Object> completionForm(Actor actor, CompletionRequest request) {
        Map<String, Object> form = new LinkedHashMap<>(actorForm(actor));
        form.put("target", request.target().code());
        form.put("reason", request.reason());
        return form;
    }

    private static Map<String, Object> actorForm(Actor actor) {
        Map<String, Object> form = new LinkedHashMap<>();
        form.put("actor", actor.id());
        form.put("roles", actor.roles().stream().sorted(Comparator.naturalOrder()).toList());
        return form;
    }

    private static String digest(Object form) {
        byte[] bytes = form instanceof byte[] b ? b : Canonical.bytes(form);
        try {
            return HEX.formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing from the JDK", e);
        }
    }

    private static String firstOf(List<String> statuses) {
        return statuses.contains("not-required") ? "not-required" : statuses.isEmpty() ? "none" : statuses.get(0);
    }

    private static Filing copy(Filing f, ProcessingStatus status, Long sequence, String previous, Instant completedAt,
            Instant updatedAt, DeadlineStatus deadlineStatus, List<String> decisionIds, FilingChanges changes) {
        return new Filing(f.id(), f.createdAt(), updatedAt, f.extensions(), f.registerCode(), f.filingType(),
                f.category(), sequence, previous, f.submittedAt(), f.effectiveAt(), completedAt, status,
                f.paymentStatus(), f.reviewStatus(), f.actorId(), f.onBehalfOfPartyId(), f.authority(), f.parties(),
                f.transferCause(), deadlineStatus, decisionIds, f.evidence(), f.corrects(), f.declaredFor(),
                f.destructionTargets(), f.retainedFilings(), f.destroys(), f.legalBasis(), f.legalHoldCheckedAt(),
                f.exportsBeforeDestruction(), f.migratedFrom(), changes);
    }
}
