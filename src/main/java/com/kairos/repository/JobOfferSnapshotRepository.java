package com.kairos.repository;

import com.kairos.domain.JobOfferSnapshot;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JobOfferSnapshotRepository {
    private static final String SELECT_SNAPSHOTS = """
            SELECT id, job_offer_id, title, content, location, work_arrangement, captured_at
            FROM job_offer_snapshots
            """;

    private final JdbcClient jdbcClient;

    public JobOfferSnapshotRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<JobOfferSnapshot> findAll() {
        return jdbcClient.sql(SELECT_SNAPSHOTS + " ORDER BY captured_at DESC, id DESC")
                .query(this::mapSnapshot)
                .list();
    }

    public Optional<JobOfferSnapshot> findById(UUID id) {
        return jdbcClient.sql(SELECT_SNAPSHOTS + " WHERE id = :id")
                .param("id", id)
                .query(this::mapSnapshot)
                .optional();
    }

    public boolean existsById(UUID id) {
        return jdbcClient.sql("SELECT EXISTS (SELECT 1 FROM job_offer_snapshots WHERE id = :id)")
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    public void create(JobOfferSnapshot snapshot) {
        jdbcClient.sql("""
                INSERT INTO job_offer_snapshots (
                    id, job_offer_id, title, content, location, work_arrangement, captured_at
                ) VALUES (
                    :id, :jobOfferId, :title, :content, :location, :workArrangement, :capturedAt
                )
                """)
                .param("id", snapshot.id())
                .param("jobOfferId", snapshot.jobOfferId())
                .param("title", snapshot.title())
                .param("content", snapshot.content())
                .param("location", snapshot.location())
                .param("workArrangement", snapshot.workArrangement())
                .param("capturedAt", OffsetDateTime.ofInstant(snapshot.capturedAt(), ZoneOffset.UTC))
                .update();
    }

    public boolean delete(UUID id) {
        return jdbcClient.sql("DELETE FROM job_offer_snapshots WHERE id = :id")
                .param("id", id)
                .update() == 1;
    }

    private JobOfferSnapshot mapSnapshot(ResultSet row, int rowNumber) throws SQLException {
        return new JobOfferSnapshot(
                row.getObject("id", UUID.class),
                row.getObject("job_offer_id", UUID.class),
                row.getString("title"),
                row.getString("content"),
                row.getString("location"),
                row.getString("work_arrangement"),
                row.getObject("captured_at", OffsetDateTime.class).toInstant()
        );
    }
}
