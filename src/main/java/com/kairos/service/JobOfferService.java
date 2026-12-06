package com.kairos.service;

import com.kairos.domain.JobOffer;
import com.kairos.repository.JobOfferRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class JobOfferService {
    private final JobOfferRepository jobOfferRepository;

    public JobOfferService(JobOfferRepository jobOfferRepository) {
        this.jobOfferRepository = jobOfferRepository;
    }

    public List<JobOffer> getJobOffers() {
        return jobOfferRepository.findAll();
    }

    public JobOffer getJobOffer(UUID id) {
        return jobOfferRepository.findById(id)
                .orElseThrow(() -> new JobOfferNotFoundException(id));
    }

    public JobOffer createJobOffer(UUID companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("companyId is required");
        }
        JobOffer offer = new JobOffer(UUID.randomUUID(), companyId);
        try {
            jobOfferRepository.create(offer);
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalArgumentException("Invalid companyId: " + companyId, exception);
        }
        return offer;
    }

    public void deleteJobOffer(UUID id) {
        try {
            if (!jobOfferRepository.delete(id)) {
                throw new JobOfferNotFoundException(id);
            }
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalStateException("Job offer is still referenced: " + id, exception);
        }
    }
}
