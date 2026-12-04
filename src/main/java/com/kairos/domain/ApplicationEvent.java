package com.kairos.domain;

import com.kairos.domain.Application.ApplicationResult;
import com.kairos.domain.Application.ApplicationStatus;
import com.kairos.validation.Checks;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A proposed, applied or rejected event concerning an application. */
public record ApplicationEvent(
        UUID id,
        UUID applicationId,
        ApplicationEventDetails details,
        ApplicationEventStatus status,
        Instant createdAt,
        Instant decidedAt
) {
    public enum ApplicationEventStatus {
        PENDING,
        APPLIED,
        REJECTED
    }

    public sealed interface ApplicationEventDetails {}

    public record ApplicationDeleted() implements ApplicationEventDetails {}

    public record StatusChanged(
            ApplicationStatus previous,
            ApplicationStatus next
    ) implements ApplicationEventDetails {
        public StatusChanged {
            Checks.required(previous, "previous");
            Checks.required(next, "next");
            if (previous == next) {
                throw new IllegalArgumentException("Status must change");
            }
        }
    }

    public record ResultChanged(
            ApplicationResult previous,
            ApplicationResult next
    ) implements ApplicationEventDetails {
        public ResultChanged {
            if (Objects.equals(previous, next)) {
                throw new IllegalArgumentException("Result must change");
            }
        }
    }

    public record StepAdded(ApplicationStep step) implements ApplicationEventDetails {
        public StepAdded {
            Checks.required(step, "step");
        }
    }

    public record StepRemoved(ApplicationStep step) implements ApplicationEventDetails {
        public StepRemoved {
            Checks.required(step, "step");
        }
    }

    public record StepChanged(
            ApplicationStep previous,
            ApplicationStep next
    ) implements ApplicationEventDetails {
        public StepChanged {
            Checks.required(previous, "previous");
            Checks.required(next, "next");
            if (!previous.id().equals(next.id())
                    || !previous.applicationId().equals(next.applicationId())) {
                throw new IllegalArgumentException("Application step identity cannot change");
            }
            if (previous.equals(next)) {
                throw new IllegalArgumentException("Application step must change");
            }
        }
    }

    public ApplicationEvent {
        Checks.required(id, "id");
        Checks.required(applicationId, "applicationId");
        Checks.required(details, "details");
        Checks.required(status, "status");
        Checks.required(createdAt, "createdAt");
        ensureBelongsToApplication(details, applicationId);

        if (status == ApplicationEventStatus.PENDING && decidedAt != null) {
            throw new IllegalArgumentException("A pending event cannot have a decision date");
        }
        if (status != ApplicationEventStatus.PENDING && decidedAt == null) {
            throw new IllegalArgumentException("A decided event requires a decision date");
        }
        if (decidedAt != null && decidedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("Decision date cannot precede creation date");
        }
    }

    public static ApplicationEvent createApplied(
            UUID applicationId,
            ApplicationEventDetails details,
            Instant at
    ) {
        return new ApplicationEvent(
                UUID.randomUUID(),
                applicationId,
                details,
                ApplicationEventStatus.APPLIED,
                at,
                at
        );
    }

    public static ApplicationEvent suggest(
            UUID applicationId,
            ApplicationEventDetails details,
            Instant at
    ) {
        return new ApplicationEvent(
                UUID.randomUUID(),
                applicationId,
                details,
                ApplicationEventStatus.PENDING,
                at,
                null
        );
    }

    public ApplicationEvent decide(ApplicationEventStatus decision, Instant at) {
        if (status != ApplicationEventStatus.PENDING) {
            throw new IllegalStateException("Event has already been decided");
        }
        if (decision == ApplicationEventStatus.PENDING) {
            throw new IllegalArgumentException("A final decision is required");
        }
        return new ApplicationEvent(
                id,
                applicationId,
                details,
                decision,
                createdAt,
                Checks.required(at, "at")
        );
    }

    private static void ensureBelongsToApplication(
            ApplicationEventDetails details,
            UUID applicationId
    ) {
        UUID owner = switch (details) {
            case ApplicationDeleted ignored -> applicationId;
            case StatusChanged ignored -> applicationId;
            case ResultChanged ignored -> applicationId;
            case StepAdded added -> added.step().applicationId();
            case StepRemoved removed -> removed.step().applicationId();
            case StepChanged changed -> changed.next().applicationId();
        };
        if (!applicationId.equals(owner)) {
            throw new IllegalArgumentException("The step belongs to another application");
        }
    }
}
