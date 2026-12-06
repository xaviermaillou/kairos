package com.kairos.service;

import java.util.UUID;

public class JobOfferNotFoundException extends RuntimeException {
    public JobOfferNotFoundException(UUID id) {
        super("Unknown job offer: " + id);
    }
}
