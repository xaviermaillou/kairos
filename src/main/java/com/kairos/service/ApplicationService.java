package com.kairos.service;

import com.kairos.domain.Application;
import com.kairos.domain.Application.ApplicationResult;
import com.kairos.domain.Application.ApplicationStatus;
import com.kairos.domain.ApplicationEvent;
import com.kairos.domain.ApplicationStep;
import com.kairos.domain.ApplicationStep.ApplicationStepFormat;
import com.kairos.domain.ApplicationStep.ApplicationStepStatus;
import com.kairos.domain.ApplicationStep.ApplicationStepType;
import com.kairos.repository.ApplicationEventRepository;
import com.kairos.repository.ApplicationRepository;
import com.kairos.repository.ApplicationStepRepository;
import com.kairos.repository.JobOfferSnapshotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationEventRepository applicationEventRepository;
    private final ApplicationStepRepository applicationStepRepository;
    private final JobOfferSnapshotRepository jobOfferSnapshotRepository;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationEventRepository applicationEventRepository,
            ApplicationStepRepository applicationStepRepository,
            JobOfferSnapshotRepository jobOfferSnapshotRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.applicationEventRepository = applicationEventRepository;
        this.applicationStepRepository = applicationStepRepository;
        this.jobOfferSnapshotRepository = jobOfferSnapshotRepository;
    }

    @Transactional(readOnly = true)
    public Application getApplication(UUID applicationId) {
        return findApplication(applicationId);
    }

    @Transactional
    public Application createApplication(UUID userId, UUID snapshotId, Instant sentAt, String channel) {
        if (userId == null || snapshotId == null || sentAt == null) {
            throw new IllegalArgumentException("userId, jobOfferSnapshotId and sentAt are required");
        }
        if (!applicationRepository.userExists(userId)) {
            throw new IllegalArgumentException("Unknown user: " + userId);
        }
        if (!jobOfferSnapshotRepository.existsById(snapshotId)) {
            throw new IllegalArgumentException("Unknown job offer snapshot: " + snapshotId);
        }
        return applicationRepository.create(UUID.randomUUID(), userId, snapshotId, sentAt, channel);
    }

    @Transactional(readOnly = true)
    public List<Application> getApplications() {
        return applicationRepository.findAll();
    }

    @Transactional
    public void removeApplication(UUID applicationId) {
        if (!applicationRepository.delete(applicationId)) {
            throw new ApplicationNotFoundException("Unknown application: " + applicationId);
        }
        applicationEventRepository.save(ApplicationEvent.createApplied(
                applicationId, new ApplicationEvent.ApplicationDeleted(), Instant.now()
        ));
    }

    @Transactional(readOnly = true)
    public List<ApplicationStep> getSteps(UUID applicationId) {
        findApplication(applicationId);
        return applicationStepRepository.findByApplicationId(applicationId);
    }

    @Transactional
    public Application changeStatus(
            UUID applicationId,
            ApplicationStatus nextStatus
    ) {
        Application application = findApplication(applicationId);

        Application updated = application.changeStatus(nextStatus);
        ApplicationEvent.StatusChanged details = new ApplicationEvent.StatusChanged(
                application.status(),
                updated.status()
        );
        ApplicationEvent event = ApplicationEvent.createApplied(
                application.id(),
                details,
                Instant.now()
        );

        Application saved = applicationRepository.save(updated);
        applicationEventRepository.save(event);

        return saved;
    }

    @Transactional
    public Application changeResult(UUID applicationId, ApplicationResult nextResult) {
        Application application = findApplication(applicationId);
        Application updated = application.changeResult(nextResult);
        ApplicationEvent.ResultChanged details = new ApplicationEvent.ResultChanged(
                application.result(),
                updated.result()
        );
        ApplicationEvent event = ApplicationEvent.createApplied(
                application.id(),
                details,
                Instant.now()
        );

        Application saved = applicationRepository.save(updated);
        applicationEventRepository.save(event);

        return saved;
    }

    @Transactional
    public ApplicationStep addStep(
            UUID applicationId,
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
    ) {
        Application application = findApplication(applicationId);
        ApplicationStep step = new ApplicationStep(
                UUID.randomUUID(),
                application.id(),
                type,
                title,
                objective,
                format,
                scheduledAt,
                participants,
                practicalInformation,
                preparationNotes,
                debrief,
                status == null ? ApplicationStepStatus.TO_SCHEDULE : status
        );
        ApplicationEvent.StepAdded details = new ApplicationEvent.StepAdded(step);
        ApplicationEvent event = ApplicationEvent.createApplied(
                application.id(),
                details,
                Instant.now()
        );

        ApplicationStep saved = applicationStepRepository.save(step);
        applicationEventRepository.save(event);

        return saved;
    }

    @Transactional
    public ApplicationStep changeStep(
            UUID applicationId,
            UUID stepId,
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
    ) {
        Application application = findApplication(applicationId);
        ApplicationStep step = applicationStepRepository.findById(applicationId, stepId)
                .orElseThrow(() -> new ApplicationStepNotFoundException(
                        "Unknown application step: " + stepId
                ));

        ApplicationStep updated = step.change(
                type,
                title,
                objective,
                format,
                scheduledAt,
                participants,
                practicalInformation,
                preparationNotes,
                debrief,
                status
        );
        ApplicationEvent.StepChanged details = new ApplicationEvent.StepChanged(step, updated);
        ApplicationEvent event = ApplicationEvent.createApplied(
                application.id(),
                details,
                Instant.now()
        );

        ApplicationStep saved = applicationStepRepository.update(updated);
        applicationEventRepository.save(event);

        return saved;
    }

    @Transactional
    public void removeStep(UUID applicationId, UUID stepId) {
        Application application = findApplication(applicationId);
        ApplicationStep step = applicationStepRepository.findById(applicationId, stepId)
                .orElseThrow(() -> new ApplicationStepNotFoundException(
                        "Unknown application step: " + stepId
                ));
        ApplicationEvent.StepRemoved details = new ApplicationEvent.StepRemoved(step);
        ApplicationEvent event = ApplicationEvent.createApplied(
                application.id(),
                details,
                Instant.now()
        );

        if (!applicationStepRepository.delete(step)) {
            throw new ApplicationStepNotFoundException("Unknown application step: " + stepId);
        }
        applicationEventRepository.save(event);
    }

    private Application findApplication(UUID applicationId) {
        return applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Unknown application: " + applicationId
                ));
    }
}
