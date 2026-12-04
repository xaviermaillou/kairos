package com.kairos.controller;

import com.kairos.domain.Application;
import com.kairos.domain.Application.ApplicationResult;
import com.kairos.domain.Application.ApplicationStatus;
import com.kairos.domain.ApplicationStep;
import com.kairos.domain.ApplicationStep.ApplicationStepFormat;
import com.kairos.domain.ApplicationStep.ApplicationStepStatus;
import com.kairos.domain.ApplicationStep.ApplicationStepType;
import com.kairos.service.ApplicationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.ZonedDateTime;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Tag(
    name = "Applications",
    description = "Gestion des candidatures et de leurs étapes"
)
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    public record ApplicationDetails(
            Application application,
            List<ApplicationStep> steps
    ) {}

    public record CreateApplicationRequest(UUID userId, UUID jobOfferSnapshotId, Instant sentAt, String channel) {}

    public record CreateApplicationResponse(UUID id) {}

    public record ChangeStatusRequest(
            ApplicationStatus status
    ) {}

    public record ChangeResultRequest(ApplicationResult result) {}

    public record AddStepRequest(
            ApplicationStepType type,
            String title,
            String objective,
            ApplicationStepFormat format,
            ZonedDateTime scheduledAt,
            List<String> participants,
            String practicalInformation,
            String preparationNotes,
            String debrief,
            ApplicationStepStatus status
    ) {}

    public record ChangeStepRequest(
            ApplicationStepType type,
            String title,
            String objective,
            ApplicationStepFormat format,
            ZonedDateTime scheduledAt,
            List<String> participants,
            String practicalInformation,
            String preparationNotes,
            String debrief,
            ApplicationStepStatus status
    ) {}

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public List<Application> getApplications() {
        return applicationService.getApplications();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateApplicationResponse createApplication(@RequestBody CreateApplicationRequest request) {
        Application application = applicationService.createApplication(
                request.userId(), request.jobOfferSnapshotId(), request.sentAt(), request.channel()
        );
        return new CreateApplicationResponse(application.id());
    }

    @GetMapping("/{id}")
    public ApplicationDetails getApplication(@PathVariable UUID id) {
        return new ApplicationDetails(
                applicationService.getApplication(id),
                applicationService.getSteps(id)
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeApplication(@PathVariable UUID id) {
        applicationService.removeApplication(id);
    }

    @PatchMapping("/{id}/status")
    public Application changeStatus(
            @PathVariable UUID id,
            @RequestBody ChangeStatusRequest request
    ) {
        if (request.status() == null) {
            throw new IllegalArgumentException("status must not be null");
        }

        return applicationService.changeStatus(id, request.status());
    }

    @PatchMapping("/{id}/result")
    public Application changeResult(
            @PathVariable UUID id,
            @RequestBody ChangeResultRequest request
    ) {
        return applicationService.changeResult(id, request.result());
    }

    @PostMapping("/{id}/steps")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationStep addStep(
            @PathVariable UUID id,
            @RequestBody AddStepRequest request
    ) {
        if (request.type() == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        if (request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }

        return applicationService.addStep(
                id,
                request.type(),
                request.title(),
                request.objective(),
                request.format(),
                request.scheduledAt(),
                request.participants(),
                request.practicalInformation(),
                request.preparationNotes(),
                request.debrief(),
                request.status()
        );
    }

    @PutMapping("/{id}/steps/{stepId}")
    public ApplicationStep changeStep(
            @PathVariable UUID id,
            @PathVariable UUID stepId,
            @RequestBody ChangeStepRequest request
    ) {
        if (request.type() == null) {
            throw new IllegalArgumentException("type must not be null");
        }
        if (request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (request.status() == null) {
            throw new IllegalArgumentException("status must not be null");
        }

        return applicationService.changeStep(
                id,
                stepId,
                request.type(),
                request.title(),
                request.objective(),
                request.format(),
                request.scheduledAt(),
                request.participants(),
                request.practicalInformation(),
                request.preparationNotes(),
                request.debrief(),
                request.status()
        );
    }

    @DeleteMapping("/{id}/steps/{stepId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeStep(
            @PathVariable UUID id,
            @PathVariable UUID stepId
    ) {
        applicationService.removeStep(id, stepId);
    }
}
