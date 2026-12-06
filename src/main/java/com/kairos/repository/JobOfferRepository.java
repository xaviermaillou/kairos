package com.kairos.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class JobOfferRepository {
    public record Offer(UUID id, UUID snapshotId, String title, String companyName, String location) {}

    private final JdbcClient jdbcClient;

    public JobOfferRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<Offer> findCurrentOffers() {
        return jdbcClient.sql("""
                SELECT DISTINCT ON (snapshot.job_offer_id)
                       snapshot.job_offer_id, snapshot.id, snapshot.title,
                       company.name AS company_name, snapshot.location
                FROM job_offer_snapshots snapshot
                JOIN job_offers offer ON offer.id = snapshot.job_offer_id
                JOIN companies company ON company.id = offer.company_id
                ORDER BY snapshot.job_offer_id, snapshot.captured_at DESC, snapshot.id DESC
                """)
                .query((row, index) -> new Offer(
                        row.getObject("job_offer_id", UUID.class),
                        row.getObject("id", UUID.class),
                        row.getString("title"),
                        row.getString("company_name"),
                        row.getString("location")
                ))
                .list();
    }

}
