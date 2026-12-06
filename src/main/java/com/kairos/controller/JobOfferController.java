package com.kairos.controller;

import com.kairos.repository.JobOfferRepository;
import com.kairos.repository.JobOfferRepository.Offer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class JobOfferController {
    private final JobOfferRepository jobOfferRepository;

    public JobOfferController(JobOfferRepository jobOfferRepository) {
        this.jobOfferRepository = jobOfferRepository;
    }

    @GetMapping("/api/job-offers")
    public List<Offer> getJobOffers() {
        return jobOfferRepository.findCurrentOffers();
    }
}
