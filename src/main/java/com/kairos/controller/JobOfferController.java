package com.kairos.controller;

import com.kairos.domain.JobOffer;
import com.kairos.repository.JobOfferRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(
    name = "Job offers",
    description = "Gestion des offres d'emploi"
)
@RestController
@RequestMapping("/api/job-offers")
public class JobOfferController {
    public record CreateJobOfferRequest(UUID companyId) {}

    private final JobOfferRepository jobOfferRepository;

    public JobOfferController(JobOfferRepository jobOfferRepository) {
        this.jobOfferRepository = jobOfferRepository;
    }

    @GetMapping
    public List<JobOffer> getJobOffers() {
        return jobOfferRepository.findAll();
    }

    @GetMapping("/{id}")
    public JobOffer getJobOffer(@PathVariable UUID id) {
        return jobOfferRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown job offer: " + id));
    }

    @PostMapping
    public ResponseEntity<JobOffer> createJobOffer(@RequestBody CreateJobOfferRequest request) {
        if (request.companyId() == null) {
            throw new IllegalArgumentException("companyId is required");
        }
        JobOffer offer = new JobOffer(UUID.randomUUID(), request.companyId());
        try {
            jobOfferRepository.create(offer);
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalArgumentException("Invalid companyId: " + offer.companyId(), exception);
        }
        return ResponseEntity.created(URI.create("/api/job-offers/" + offer.id())).body(offer);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteJobOffer(@PathVariable UUID id) {
        try {
            if (!jobOfferRepository.delete(id)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown job offer: " + id);
            }
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalStateException("Job offer is still referenced: " + id, exception);
        }
    }
}
