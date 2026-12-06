package com.kairos.repository;

import com.kairos.domain.JobOffer;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JobOfferRepository {
    private final JdbcClient jdbcClient;

    public JobOfferRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<JobOffer> findAll() {
        return jdbcClient.sql("""
                SELECT id, company_id
                FROM job_offers
                ORDER BY id
                """)
                .query(this::mapJobOffer)
                .list();
    }

    public Optional<JobOffer> findById(UUID id) {
        return jdbcClient.sql("SELECT id, company_id FROM job_offers WHERE id = :id")
                .param("id", id)
                .query(this::mapJobOffer)
                .optional();
    }

    public void create(JobOffer offer) {
        jdbcClient.sql("INSERT INTO job_offers (id, company_id) VALUES (:id, :companyId)")
                .param("id", offer.id())
                .param("companyId", offer.companyId())
                .update();
    }

    public boolean delete(UUID id) {
        return jdbcClient.sql("DELETE FROM job_offers WHERE id = :id")
                .param("id", id)
                .update() == 1;
    }

    private JobOffer mapJobOffer(ResultSet row, int rowNumber) throws SQLException {
        return new JobOffer(row.getObject("id", UUID.class), row.getObject("company_id", UUID.class));
    }
}
