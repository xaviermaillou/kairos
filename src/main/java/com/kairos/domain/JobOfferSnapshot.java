package com.kairos.domain;

import com.kairos.validation.Checks;

import java.time.Instant;
import java.util.UUID;

/** Immutable capture of a job offer at a point in time. */
public record JobOfferSnapshot(
        UUID id,
        UUID jobOfferId,
        String title,
        String content,
        String location,
        String workArrangement,
        Instant capturedAt
) {
    public JobOfferSnapshot {
        Checks.required(id, "id");
        Checks.required(jobOfferId, "jobOfferId");
        Checks.text(title, "title");
        Checks.text(content, "content");
        Checks.required(capturedAt, "capturedAt");
    }
}
