package com.kairos.repository;

import com.kairos.domain.JobOfferSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.net.URI;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JobOfferSourceRepository {
    private static final String SELECT_SOURCES = """
            SELECT id, job_offer_id, url, platform, external_id, collected_at
            FROM job_offer_sources
            """;

    private final JdbcClient jdbcClient;

    public JobOfferSourceRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<JobOfferSource> findAll() {
        return jdbcClient.sql(SELECT_SOURCES + " ORDER BY collected_at DESC, id DESC")
                .query(this::mapSource)
                .list();
    }

    public Optional<JobOfferSource> findById(UUID id) {
        return jdbcClient.sql(SELECT_SOURCES + " WHERE id = :id")
                .param("id", id)
                .query(this::mapSource)
                .optional();
    }

    public JobOfferSource save(JobOfferSource source) {
        jdbcClient.sql("""
                INSERT INTO job_offer_sources (id, job_offer_id, url, platform, external_id, collected_at)
                VALUES (:id, :jobOfferId, :url, :platform, :externalId, :collectedAt)
                ON CONFLICT (id) DO UPDATE SET
                    job_offer_id = EXCLUDED.job_offer_id,
                    url = EXCLUDED.url,
                    platform = EXCLUDED.platform,
                    external_id = EXCLUDED.external_id,
                    collected_at = EXCLUDED.collected_at
                """)
                .param("id", source.id())
                .param("jobOfferId", source.jobOfferId())
                .param("url", source.url().toString())
                .param("platform", source.platform())
                .param("externalId", source.externalId())
                .param("collectedAt", OffsetDateTime.ofInstant(source.collectedAt(), ZoneOffset.UTC))
                .update();
        return source;
    }

    public boolean delete(UUID id) {
        return jdbcClient.sql("DELETE FROM job_offer_sources WHERE id = :id")
                .param("id", id)
                .update() == 1;
    }

    private JobOfferSource mapSource(ResultSet row, int rowNumber) throws SQLException {
        return new JobOfferSource(
                row.getObject("id", UUID.class),
                row.getObject("job_offer_id", UUID.class),
                URI.create(row.getString("url")),
                row.getString("platform"),
                row.getString("external_id"),
                row.getObject("collected_at", OffsetDateTime.class).toInstant()
        );
    }
}
