package com.kairos.controller;

import com.kairos.domain.JobOffer;
import com.kairos.service.JobOfferService;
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

    private final JobOfferService jobOfferService;

    public JobOfferController(JobOfferService jobOfferService) {
        this.jobOfferService = jobOfferService;
    }

    @GetMapping
    public List<JobOffer> getJobOffers() {
        return jobOfferService.getJobOffers();
    }

    @GetMapping("/{id}")
    public JobOffer getJobOffer(@PathVariable UUID id) {
        return jobOfferService.getJobOffer(id);
    }

    @PostMapping
    public ResponseEntity<JobOffer> createJobOffer(@RequestBody CreateJobOfferRequest request) {
        JobOffer offer = jobOfferService.createJobOffer(request.companyId());
        return ResponseEntity.created(URI.create("/api/job-offers/" + offer.id())).body(offer);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteJobOffer(@PathVariable UUID id) {
        jobOfferService.deleteJobOffer(id);
    }
}
